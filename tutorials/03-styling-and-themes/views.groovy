views {
    styles {
        canvas background: '#f8fafc'

        // 1. Default baseline
        style {
            shape 'rounded'
            fill '#ffffff'
            stroke '#475569'
        }
        // 2. By kind
        style(kind: 'actor') { shape 'person'; fill '#dbeafe'; stroke '#1d4ed8' }
        style(kind: 'service') { shape 'rounded'; fill '#e0f2fe'; stroke '#0284c7' }
        style(kind: 'database') { shape 'cylinder'; fill '#fef3c7'; stroke '#d97706' }
        style(kind: 'topic') { shape 'hexagon'; fill '#f3e8ff'; stroke '#9333ea' }
        // 3. By tag
        style(tag: 'critical') { strokeWidth 2.5; badge 'CORE' }
        // 4. By predicate on props
        style({ el -> el.prop('pii') == true }) { stroke '#dc2626'; badge 'PII' }

        edgeStyle { stroke '#475569' }
        edgeStyle(tag: 'async') {
            stroke '#9333ea'
            dashed true
            animated true
        }
    }

    view('styled-lr') {
        title 'Styled Flow (Left to Right)'
        layout direction: 'LR', rankSpacing: 85, nodeSpacing: 45
        includeAll()

        nodeLabel { el ->
            def tech = el.prop('tech')
            tech ? "${el.name()}\n(${tech})" : el.name()
        }
        edgeLabel { rel ->
            def proto = rel.prop('protocol')
            proto ? "${rel.label()} [${proto}]" : rel.label()
        }
    }
}
