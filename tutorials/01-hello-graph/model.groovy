model('Hello Graph') {
    def app = element('app', 'web-app', 'Web App')
    def db = element('db', 'orders-db', 'Orders DB')

    app >> db
}
