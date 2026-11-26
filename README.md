# grrrrreat

An extensible, Structurizr-inspired architecture &amp; graph visualization engine implemented in **pure Java 25**, where the **only Groovy code** lives in user-authored scripts:
1. **Model files** (`model.groovy`) — hierarchical graph &amp; domain vocabulary definitions
2. **Visualization files** (`views.groovy`) — themes, styling rules, view selection/projection, viewer selection, and transforms
3. **Optional driver scripts** (`render.groovy`) — lightweight Groovy scripts that link a model + visualization file and output HTML/CSS/JS diagrams

## Architecture

Multi-module Java 25 Maven reactor:
- **`grrrrreat-core`** (`grrrrreat-core/src/main/java/grrrrreat`): Zero-dependency Java 25 core:
  - `grrrrreat.model`: Generic hierarchical graph (`Model`, `Element`, `Relationship`, `Vocabulary`, `ElementKind`, `RelationKind`, `ValidationIssue`, `SourceSpan`). No built-in C4 assumptions—every element and relation kind is user-defined (or ad-hoc).
  - `grrrrreat.view`: Declarative `ViewSpec`, `Theme`, cascading `Style` / `EdgeStyle` rules, and `ViewProjector` producing the viewer-agnostic `ResolvedView` IR (including ancestor resolution and implied relationship roll-up).
  - `grrrrreat.ext`: Extensibility SPI (`ModelExtension`, `ViewExtension`, `ViewTransform`, `ImpliedRelationshipStrategy`).
  - `grrrrreat.render`: Pluggable `HtmlViewer` SPI + `HtmlRenderer` + built-in `ElkGraphViewer` (`viewer 'elk'`, using pinned **ELK.js `0.13.0`** from jsDelivr CDN with optional animated edge flow lines) and `ModelListingViewer` (`viewer 'model'`, displaying the raw modeled elements, relationships, and JSON as a scrollable HTML catalog page).
- **`grrrrreat-dsl-antlr`**: Scaffold for the upcoming ANTLR4 keyword-free `.grr` parser and semantic analyzer.
- **`grrrrreat-lsp`**: Scaffold for the Language Server Protocol (LSP) server powered by `grrrrreat-dsl-antlr` and `SourceSpan` diagnostics.
- **`grrrrreat-dsl-groovy`** *(disabled by default; opt-in via `-Pgroovy`)*: Legacy Groovy 5 DSL frontend (`ModelDsl`, `ViewDsl`, `DriverDsl`), `GrrrrreatEngine`, and `DemoRunner`.

## Quick Start (Driver Script)

```groovy
// examples/commerce/render.groovy
def m = loadModel('model.groovy')
def v = loadViews('views.groovy', m)

render(v, 'landscape', 'landscape.html')
renderAll(v, 'index.html')
```

Or invoke directly from Java:

```java
GrrrrreatEngine engine = GrrrrreatEngine.createDefault();
Model model = engine.loadModel(Path.of("examples/commerce/model.groovy"));
ViewSet views = engine.loadViews(Path.of("examples/commerce/views.groovy"), model);
String html = engine.renderHtml(views); // interactive multi-view HTML explorer
```

## Model DSL Example (`examples/commerce/model.groovy`)

```groovy
model('Acme Commerce Platform') {
    vocabulary('commerce-vocab') {
        elementKind('domain') { allows 'service', 'datastore', 'topic' }
        elementKind('service') {
            validate { el -> el.prop('owner') ? null : "Missing owner on ${el.id()}" }
        }
        relationKind('calls')
    }

    domain('commerce', 'Commerce Domain') {
        def orders = service('orders', 'Order Service') {
            props owner: 'orders-team'
        }
        orders.calls('payments', 'Authorizes payment') // forward reference
    }

    service('payments', 'Payments Service') {
        props owner: 'payments-team'
    }
}
```

## Visualization DSL Example (`examples/commerce/views.groovy`)

```groovy
views {
    theme('acme') {
        style(kind: 'service') { shape 'rounded'; fill '#e0f2fe'; stroke '#0284c7' }
        edgeStyle(tag: 'async') { dashed true; animated true; stroke '#9333ea' }
    }

    view('landscape') {
        useTheme 'acme'
        viewer 'elk' // default; or 'model' for raw model listing, or any custom registered HtmlViewer
        layout direction: 'LR'
        animateEdges false // optional view-wide animated flow lines (also toggleable via the toolbar Flow button)
        includeKind 'domain'
        impliedRelationships true
    }

    view('model-definition') {
        title 'Model Definition'
        viewer 'model'
    }
}
```

## Extensibility Points

Register extensions via `GrrrrreatEngine.builder()` in Java:
- `registerExtension(ModelExtension)` — contribute reusable vocabularies, DSL macros, model validators, and post-processors.
- `registerViewExtension(ViewExtension)` — contribute view DSL macros and `ViewTransform`s.
- `registerTransform(ViewTransform)` — rewrite `ResolvedView` IR before rendering.
- `registerViewer(HtmlViewer)` — plug in custom HTML/CSS/JS visualizations (e.g., Cytoscape, D3 treemap, dependency matrix, or table views) with their own CDN or inline `WebAsset`s.

## Tutorials

New to modeling with `grrrrreat`? Start with the progressive, hands-on lessons in [tutorials/README.md](tutorials/README.md) (`01-hello-graph` through `07-validation-and-rules`).

## Build, Test & Demo

```bash
mvn test
```

Run all example driver scripts into `demo-out/` (open the resulting `.html` files in any browser):

```bash
mvn -q -pl grrrrreat-dsl-groovy -am package -DskipTests dependency:build-classpath -Dmdep.outputFile=target/cp.txt
java -cp "grrrrreat-core/target/classes:grrrrreat-dsl-groovy/target/classes:$(cat grrrrreat-dsl-groovy/target/cp.txt)" grrrrreat.demo.DemoRunner
# Or run a specific driver script:
java -cp "grrrrreat-core/target/classes:grrrrreat-dsl-groovy/target/classes:$(cat grrrrreat-dsl-groovy/target/cp.txt)" grrrrreat.demo.DemoRunner examples/commerce/render.groovy --out demo-out/commerce
```
