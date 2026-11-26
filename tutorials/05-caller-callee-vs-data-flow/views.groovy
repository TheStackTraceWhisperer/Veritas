views {
    styles {
        style(kind: 'class') { shape 'box'; fill '#e0f2fe'; stroke '#0284c7' }
        style(kind: 'webservice') { shape 'rounded'; fill '#fce7f3'; stroke '#db2777' }
        style(kind: 'table') { shape 'cylinder'; fill '#fef3c7'; stroke '#d97706' }
        style(kind: 'cache') { shape 'cylinder'; fill '#fee2e2'; stroke '#dc2626' }
        style(kind: 'topic') { shape 'hexagon'; fill '#f3e8ff'; stroke '#9333ea' }
        style(kind: 'file') { shape 'pill'; fill '#ecfdf5'; stroke '#059669' }

        edgeStyle(tag: 'control-flow') { stroke '#334155'; color '#1e293b' }
        edgeStyle(tag: 'data-flow') { stroke '#0d9488'; color '#0f766e'; dashed true; animated true }
        edgeStyle(tag: 'async') { stroke '#9333ea'; color '#6b21a8'; dashed true; animated true }
    }

    view('caller-callee') {
        title '1. Caller-Callee (Control Flow Only)'
        layout direction: 'TB', rankSpacing: 70
        includeAll()
        filterEdges { rel -> rel.hasTag('control-flow') }
    }

    view('data-flow') {
        title '2. Data Flow Only'
        layout direction: 'LR', rankSpacing: 85
        animateEdges true
        includeAll()
        filterEdges { rel -> rel.hasTag('data-flow') }
    }

    view('combined') {
        title '3. Combined Control + Data Flow'
        layout direction: 'LR', rankSpacing: 90, nodeSpacing: 50
        includeAll()
    }

    view('model-definition') {
        title '4. Raw Model Listing'
        viewer 'model'
    }
}
