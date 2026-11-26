views {
    styles {
        style(kind: 'service') { shape 'rounded'; fill '#e0f2fe'; stroke '#0284c7' }
        style(kind: 'database') { shape 'cylinder'; fill '#fef3c7'; stroke '#d97706' }
        style(kind: 'topic') { shape 'hexagon'; fill '#f3e8ff'; stroke '#9333ea' }
        edgeStyle(tag: 'async') { stroke '#9333ea'; dashed true; animated true }
    }

    view('all') {
        title 'Full Platform'
        layout direction: 'LR', rankSpacing: 85
        includeAll()
    }

    // Dynamically generate one focused view for every service in the model
    model.elementsOfKind('service').each { svc ->
        view("focus-${svc.id()}") {
            title "Service Focus: ${svc.name()}"
            layout direction: 'LR'
            scope svc.id(), depth: 0
            includeNeighbors depth: 1
        }
    }

    view('model-definition') {
        title 'Raw Model Listing'
        viewer 'model'
    }
}
