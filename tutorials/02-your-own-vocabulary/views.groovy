views {
    view('diagram') {
        title 'Order Service Overview'
        includeAll()
    }

    view('raw-model') {
        title 'Raw Model Listing'
        description 'Inspect all modeled elements, tags, properties, and relationships'
        viewer 'model'
    }
}
