views {
    styles {
        style(kind: 'system') { fill '#f1f5f9'; stroke '#64748b'; dashed true }
        style(kind: 'container') { fill '#eff6ff'; stroke '#3b82f6'; dashed true }
        style(kind: 'database') { fill '#fffbeb'; stroke '#d97706'; dashed true }
        style(kind: 'component') { shape 'rounded'; fill '#e0f2fe'; stroke '#0284c7' }
        style(kind: 'table') { shape 'box'; fill '#fef3c7'; stroke '#d97706' }
        style(kind: 'topic') { shape 'hexagon'; fill '#f3e8ff'; stroke '#9333ea' }
        style(kind: 'cache') { shape 'cylinder'; fill '#fee2e2'; stroke '#dc2626' }
        edgeStyle(tag: 'async') { stroke '#9333ea'; dashed true; animated true }
    }

    view('system-level') {
        title '1. System-to-System Landscape (Implied Roll-Up)'
        layout direction: 'LR', rankSpacing: 85
        includeKind 'system', 'topic', 'cache'
        impliedRelationships true
    }

    view('zoom-orders') {
        title '2. Zoom into Orders System (With Containers)'
        layout direction: 'LR', rankSpacing: 75
        scope 'orders-system', depth: 2
        includeNeighbors depth: 1
        impliedRelationships true
    }

    view('zoom-both-systems') {
        title '3. Both Systems Expanded (With Containers)'
        layout direction: 'LR', rankSpacing: 75
        scope 'orders-system', depth: 2
        scope 'billing-system', depth: 2
        includeNeighbors depth: 1
        impliedRelationships true
    }

    view('flat-components') {
        title '4. Flat Component & Store View (No Containers)'
        layout direction: 'LR', rankSpacing: 75
        includeKind 'component', 'table', 'topic', 'cache'
        includeAncestors false
    }
}
