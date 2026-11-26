views {
    defaultTheme 'acme'

    theme('acme') {
        canvas background: '#f8fafc', font: 'Inter, system-ui, sans-serif'

        style {
            shape 'rounded'
            fill '#ffffff'
            stroke '#475569'
            color '#0f172a'
        }
        style(kind: 'actor') {
            shape 'person'
            fill '#dbeafe'
            stroke '#1d4ed8'
            color '#1e3a8a'
        }
        style(kind: 'domain') {
            fill '#f1f5f9'
            stroke '#64748b'
            dashed true
        }
        style(kind: 'service') {
            shape 'rounded'
            fill '#e0f2fe'
            stroke '#0284c7'
            color '#0c4a6e'
        }
        style(kind: 'module') {
            shape 'box'
            fill '#ecfeff'
            stroke '#0891b2'
        }
        style(kind: 'datastore') {
            shape 'cylinder'
            fill '#fef3c7'
            stroke '#d97706'
            color '#78350f'
        }
        style(kind: 'topic') {
            shape 'hexagon'
            fill '#f3e8ff'
            stroke '#9333ea'
            color '#581c87'
        }
        style(tag: 'critical') {
            strokeWidth 2.5
            badge 'CORE'
        }
        style(tag: 'external') {
            fill '#e2e8f0'
            stroke '#64748b'
            dashed true
            badge 'EXT'
        }

        edgeStyle {
            stroke '#475569'
            color '#334155'
        }
        edgeStyle(tag: 'async') {
            stroke '#9333ea'
            color '#6b21a8'
            dashed true
            animated true
        }
    }

    view('landscape') {
        title 'Commerce Platform Landscape'
        description 'High-level domains and actors with implied cross-domain relationships'
        layout direction: 'LR', rankSpacing: 85, nodeSpacing: 50
        includeKind 'actor', 'domain'
        include 'stripe'
        impliedRelationships true
    }

    view('commerce-detail') {
        title 'Commerce Domain Services'
        description 'Services inside Commerce alongside immediate external neighbors'
        layout direction: 'TB', rankSpacing: 75, nodeSpacing: 45
        scope 'commerce', depth: 1
        includeNeighbors depth: 1
        impliedRelationships true

        nodeLabel { el ->
            def tech = el.prop('tech')
            tech ? "${el.name()}\n(${tech})" : el.name()
        }
    }

    view('orders-internals') {
        title 'Order Service Internals'
        description 'Modules and storage inside Order Service with immediate dependencies'
        layout direction: 'LR', rankSpacing: 80, nodeSpacing: 40
        scope 'orders', depth: 1
        includeNeighbors depth: 1
        includeAncestors false
    }

    view('model-definition') {
        title 'Model Definition'
        description 'Raw modeled elements, properties, and relationships'
        viewer 'model'
    }
}
