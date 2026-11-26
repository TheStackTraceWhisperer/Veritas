views {
    defaultTheme 'lineage'

    theme('lineage') {
        canvas background: '#fefce8', font: 'Inter, system-ui, sans-serif'

        style {
            shape 'rounded'
            fill '#ffffff'
            stroke '#64748b'
            color '#0f172a'
        }
        style(kind: 'source') {
            shape 'cylinder'
            fill '#e0f2fe'
            stroke '#0369a1'
        }
        style(kind: 'pipeline') {
            fill '#f8fafc'
            stroke '#475569'
            dashed true
        }
        style(kind: 'stage') {
            shape 'box'
            fill '#ecfdf5'
            stroke '#059669'
        }
        style(kind: 'dataset') {
            shape 'cylinder'
            fill '#ede9fe'
            stroke '#7c3aed'
        }
        style(kind: 'artifact') {
            shape 'hexagon'
            fill '#fce7f3'
            stroke '#db2777'
            badge 'ML'
        }
        style(kind: 'dashboard') {
            shape 'pill'
            fill '#ffedd5'
            stroke '#ea580c'
        }
        // Dynamic predicate rule: highlight any node carrying PII
        style({ el -> el.prop('pii') == true }) {
            stroke '#dc2626'
            strokeWidth 2.5
            badge 'PII'
        }

        edgeStyle(kind: 'monitors') {
            dashed true
            stroke '#d97706'
        }
    }

    view('end-to-end') {
        title 'End-to-End ML Lineage'
        layout direction: 'LR', rankSpacing: 85, nodeSpacing: 45
        animateEdges true
        includeAll()
    }

    view('non-pii-serving') {
        title 'Non-PII Serving & Feature Flow'
        layout direction: 'LR', rankSpacing: 80, nodeSpacing: 45
        includeAll()
        exclude { el -> el.prop('pii') == true }
        impliedRelationships true
    }

    // Dynamically generate one focused view per pipeline in the model
    model.elementsOfKind('pipeline').each { pipeline ->
        view("pipeline-${pipeline.id()}") {
            title "Pipeline: ${pipeline.name()}"
            layout direction: 'TB', rankSpacing: 70, nodeSpacing: 40
            scope pipeline.id(), depth: 1
            includeNeighbors depth: 1
        }
    }

    view('model-definition') {
        title 'Model Definition'
        description 'Raw ML lineage model elements, datasets, and relationships'
        viewer 'model'
    }
}
