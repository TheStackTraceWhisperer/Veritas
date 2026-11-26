views {
    styles {
        style(kind: 'service') { fill '#f1f5f9'; stroke '#0284c7'; dashed true }
        style(kind: 'module') { shape 'box'; fill '#e0f2fe'; stroke '#0284c7' }
        style(kind: 'datastore') { shape 'cylinder'; fill '#fef3c7'; stroke '#d97706' }
        style(tag: 'pii') { stroke '#dc2626'; badge 'PII' }
    }

    view('governed-diagram') {
        title 'Governed Architecture'
        layout direction: 'LR'
        includeAll()
        nodeLabel { el ->
            def owner = el.prop('owner')
            owner ? "${el.name()}\n@${owner}" : el.name()
        }
    }

    view('compliance-table') {
        title 'Compliance & Ownership Catalog'
        viewer 'model'
    }
}
