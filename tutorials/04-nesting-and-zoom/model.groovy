model('Multi-Zoom Commerce') {
    vocabulary('arch') {
        elementKind('system')
        elementKind('container')
        elementKind('component')
        elementKind('database')
        elementKind('table')
        elementKind('topic')
        elementKind('cache')

        relationKind('calls')
        relationKind('readsFrom')
        relationKind('writesTo')
        relationKind('publishes') { tags 'async' }
        relationKind('consumes') { tags 'async' }
    }

    // Standalone shared infrastructure (not contained in any system)
    def orderTopic = topic('order-events', 'order.events')
    def sessionCache = cache('redis-sessions', 'Redis Session Cache')

    system('orders-system', 'Orders System') {
        container('orders-api', 'Orders API') {
            def controller = component('order-controller', 'OrderController')
            def service = component('order-service', 'OrderService')
            controller.calls(service, 'placeOrder()')
        }
        database('orders-db', 'Orders Database') {
            def ordersTable = table('orders-tbl', 'orders')
            element('order-service').writesTo(ordersTable, 'INSERT order')
        }
    }

    system('billing-system', 'Billing System') {
        container('billing-worker', 'Billing Worker') {
            def consumer = component('payment-consumer', 'PaymentConsumer')
            def ledger = component('ledger-writer', 'LedgerWriter')
            consumer.calls(ledger, 'recordCharge()')
        }
        database('billing-db', 'Billing Database') {
            def ledgerTable = table('ledger-tbl', 'ledger_entries')
            element('ledger-writer').writesTo(ledgerTable, 'INSERT posting')
        }
    }

    // Cross-system & shared-infra edges wired at component level
    element('order-controller').readsFrom(sessionCache, 'GET session')
    element('order-service').publishes(orderTopic, 'OrderPlaced')
    element('payment-consumer').consumes(orderTopic, 'OrderPlaced')
}
