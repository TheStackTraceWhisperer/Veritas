model('Modular Microservices') {
    includeVocabulary 'vocab.groovy'
    include 'shared-infra.groovy'

    def addServiceWithDb = { String id, String label, String team ->
        def svc = service(id, label) {
            props owner: team
        }
        def db = database("${id}-db", "${label} DB") {
            props owner: team
        }
        svc.writesTo(db, 'Persists state')
        svc
    }

    def domains = [
            [id: 'orders', label: 'Orders', team: 'orders-team', role: 'publishes'],
            [id: 'inventory', label: 'Inventory', team: 'warehouse-team', role: 'consumes'],
            [id: 'notifications', label: 'Notifications', team: 'comms-team', role: 'consumes']
    ]

    domains.each { d ->
        def svc = addServiceWithDb(d.id, d.label, d.team)
        if (d.role == 'publishes') {
            svc.publishes('domain-events', "${d.label}Event")
        } else {
            svc.consumes('domain-events', 'OrdersEvent')
        }
    }
}
