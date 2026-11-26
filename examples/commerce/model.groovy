model('Acme Commerce Platform') {
    description 'Event-driven e-commerce ordering and billing architecture'

    vocabulary('commerce-vocab') {
        elementKind('actor') {
            tags 'person'
        }
        elementKind('domain') {
            allows 'service', 'datastore', 'topic'
        }
        elementKind('service') {
            allows 'module', 'datastore'
            validate { el ->
                if (!el.hasTag('external') && !el.prop('owner')) {
                    return "Internal service '${el.id()}' must define an 'owner' property"
                }
                null
            }
        }
        elementKind('module')
        elementKind('datastore') {
            tags 'storage'
        }
        elementKind('topic') {
            tags 'async'
        }

        relationKind('uses')
        relationKind('calls')
        relationKind('publishes') {
            tags 'async'
        }
        relationKind('consumes') {
            tags 'async'
        }
        relationKind('readsFrom')
        relationKind('writesTo')
    }

    def customer = actor('customer', 'Shopper') {
        description 'End-user browsing and placing orders'
    }

    def ops = actor('ops', 'Operations Analyst') {
        description 'Monitors payment settlements and order exceptions'
    }

    domain('commerce', 'Commerce Domain') {
        description 'Core storefront, catalog, and order orchestration'

        def gateway = service('gateway', 'API Gateway') {
            description 'Edge HTTP routing and authentication'
            props owner: 'platform-team', tech: 'Netty'
        }

        def orders = service('orders', 'Order Service') {
            description 'Manages checkout lifecycle and order state'
            tags 'critical'
            props owner: 'orders-team', tech: 'Java 25'

            def orderApi = module('order-api', 'Order REST API') {
                description 'Validates cart payloads and starts checkout'
            }
            def orderSaga = module('order-saga', 'Checkout Saga') {
                description 'Coordinates inventory reservation and payment capture'
            }
            def ordersDb = datastore('orders-db', 'Orders PostgreSQL') {
                description 'Stores orders and saga state'
                props engine: 'PostgreSQL 17'
            }

            orderApi.calls(orderSaga, 'Starts checkout')
            orderSaga.writesTo(ordersDb, 'Persists order state')
        }

        def catalog = service('catalog', 'Catalog Service') {
            description 'Product inventory and pricing'
            props owner: 'catalog-team', tech: 'Groovy'

            def catalogDb = datastore('catalog-db', 'Catalog Store') {
                description 'Product SKU index'
                props engine: 'Redis + Postgres'
            }
            relate('catalog', catalogDb, 'readsFrom', 'Queries SKUs')
        }

        def events = topic('events', 'Order Events') {
            description 'Kafka topic for OrderCreated and OrderPaid'
            props broker: 'Kafka'
        }

        customer.uses(gateway, 'Browses & checks out') {
            props protocol: 'HTTPS'
        }
        gateway.calls('order-api', 'POST /orders') {
            props protocol: 'HTTP/2'
        }
        gateway.calls(catalog, 'GET /products')
        element('order-saga').calls(catalog, 'Reserves stock')
        element('order-saga').publishes(events, 'OrderCreated')
    }

    domain('billing', 'Billing Domain') {
        description 'Payment authorization and ledger reconciliation'

        def payments = service('payments', 'Payments Service') {
            description 'Authorizes and settles customer payments'
            tags 'critical', 'pci'
            props owner: 'payments-team', tech: 'Java 25'

            def ledgerDb = datastore('ledger-db', 'Payment Ledger') {
                description 'Immutable double-entry ledger'
                tags 'pci'
            }
            relate('payments', ledgerDb, 'writesTo', 'Appends postings')
        }

        def stripe = service('stripe', 'Stripe Gateway') {
            description 'External card processor'
            tags 'external'
        }

        payments.consumes('events', 'OrderCreated')
        payments.calls(stripe, 'Captures charge') {
            props protocol: 'REST/TLS'
        }
        ops.uses(payments, 'Audits settlements')
    }

    element('order-saga').calls('payments', 'Authorizes payment') {
        props protocol: 'gRPC'
    }
}
