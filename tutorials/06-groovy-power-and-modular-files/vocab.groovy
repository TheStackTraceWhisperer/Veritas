vocabulary('platform-vocab') {
    elementKind('service')
    elementKind('database')
    elementKind('topic')

    relationKind('writesTo')
    relationKind('publishes') { tags 'async' }
    relationKind('consumes') { tags 'async' }
}
