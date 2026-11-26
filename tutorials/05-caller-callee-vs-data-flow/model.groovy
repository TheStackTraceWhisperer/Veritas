model('Orders Data & Control Flow') {
    vocabulary('code-and-data') {
        elementKind('class')
        elementKind('webservice')
        elementKind('table')
        elementKind('cache')
        elementKind('topic')
        elementKind('file')

        relationKind('calls') { tags 'control-flow' }
        relationKind('reads') { tags 'data-flow' }
        relationKind('writes') { tags 'data-flow' }
        relationKind('streams') { tags 'data-flow', 'async' }
        relationKind('exports') { tags 'data-flow' }
    }

    def controller = element('class', 'ctrl', 'CheckoutController.java')
    def service = element('class', 'svc', 'OrderService.java')
    def repo = element('class', 'repo', 'OrderRepository.java')
    def exporter = element('class', 'exporter', 'DailyReportJob.java')

    def fraudApi = webservice('fraud-api', 'FraudCheck REST API')
    def ordersTbl = table('orders-tbl', 'db.orders')
    def cache = cache('order-cache', 'Redis Order Cache')
    def topic = topic('order-topic', 'kafka: orders.placed')
    def csvFile = file('daily-csv', 'daily_orders.csv')

    // 1. Caller-callee (control flow)
    controller.calls(service, 'submitOrder()')
    service.calls(fraudApi, 'POST /score')
    service.calls(repo, 'saveOrder()')
    service.calls(cache, 'put(orderId)')
    exporter.calls(repo, 'findPaidToday()')

    // 2. Data flow (follows where payloads actually move)
    controller.writes(service, 'CartDTO')
    fraudApi.streams(service, 'RiskScore')
    service.writes(ordersTbl, 'Order row')
    ordersTbl.reads(repo, 'ResultSet<Order>')
    repo.reads(exporter, 'List<Order>')
    service.streams(topic, 'OrderPlaced Avro')
    exporter.exports(csvFile, 'UTF-8 CSV rows')
}
