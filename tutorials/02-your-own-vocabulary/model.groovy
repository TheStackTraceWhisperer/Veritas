model('Order Service Basics') {
    vocabulary('app-vocab') {
        elementKind('service')
        elementKind('database')
        elementKind('queue')

        relationKind('calls')
        relationKind('writesTo')
        relationKind('publishes') {
            tags 'async'
        }
    }

    def api = service('api', 'Orders API') {
        description 'Accepts customer checkout requests'
        tags 'http', 'tier-1'
        props language: 'Java 25', port: 8080
    }

    def db = database('orders-db', 'Orders PostgreSQL') {
        description 'Stores order headers and line items'
        props engine: 'PostgreSQL 17'
    }

    api.writesTo(db, 'INSERT orders')
    // Forward reference: 'audit-queue' is declared below
    api.publishes('audit-queue', 'OrderPlaced event')

    queue('audit-queue', 'Audit Events Topic') {
        description 'Downstream audit log stream'
        props broker: 'Kafka'
    }
}
