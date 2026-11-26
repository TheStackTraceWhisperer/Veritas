model('Checkout Flow') {
    vocabulary('v') {
        elementKind('actor')
        elementKind('service')
        elementKind('database')
        elementKind('topic')

        relationKind('uses')
        relationKind('writesTo')
        relationKind('publishes') { tags 'async' }
    }

    def user = actor('user', 'Shopper')
    def checkout = service('checkout', 'Checkout API') {
        tags 'critical'
        props tech: 'Java 25'
    }
    def db = database('checkout-db', 'Checkout DB') {
        props tech: 'PostgreSQL', pii: true
    }
    def events = topic('order-events', 'Order Events') {
        props tech: 'Kafka'
    }

    user.uses(checkout, 'POST /checkout') { props protocol: 'HTTPS' }
    checkout.writesTo(db, 'Saves order') { props protocol: 'JDBC' }
    checkout.publishes(events, 'OrderCreated') { props protocol: 'Kafka' }
}
