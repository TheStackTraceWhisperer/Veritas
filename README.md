# Veritas

An extensible, Structurizr-inspired hierarchical graph modeling &amp; HTML/CSS/JS visualization engine implemented in **pure Java 25**, paired with a keyword-free **ANTLR4 `.vrt` DSL**, a standalone **CLI**, and a compiler-backed **Language Server Protocol (LSP)** server.

## Live Interactive Previews

- [Examples Index](https://thestacktracewhisperer.github.io/Veritas/)
- [Acme Commerce Platform (6 views)](https://thestacktracewhisperer.github.io/Veritas/commerce.html)
- [Orders Control &amp; Data Flow (5 views)](https://thestacktracewhisperer.github.io/Veritas/orders-flow.html)
- [Layout &amp; Viewer Showcase (11 views — all ELK algorithms + D3 Force, Cytoscape, and 3D WebGL)](https://thestacktracewhisperer.github.io/Veritas/layout-showcase.html)

## Architecture

Multi-module Java 25 Maven reactor:

- **`veritas-core`**: Zero-runtime-dependency graph modeling core:
  - `veritas.model`: Generic hierarchical graph (`Model`, `Element`, `Relationship`), custom user-defined domain vocabularies (`veritas.model.vocabulary`), and validation with exact source spans (`veritas.model.validation`). No built-in C4 assumptions—every element and relation kind is user-defined.
  - `veritas.view`: Declarative `ViewSpecification`, themes/rules (`veritas.view.style`), and `ViewProjector` (`veritas.view.projection`) resolving ancestor hierarchies, neighbor expansion, and implied relationship roll-ups.
  - `veritas.extension`: Extensibility SPI (`ModelExtension`, `ViewExtension`, `ViewTransform`, `ImpliedRelationshipStrategy`).
  - `veritas.render`: Pluggable `HtmlViewer` SPI + `HtmlRenderer` + built-in viewers (`ElkGraphViewer` exposing `layered`, `stress`, `radial`, `mrtree`, `force`, `box`, and `rectpacking` plus `orthogonal`/`polyline`/`splines` edge routing via **ELK.js `0.13.0`**; `ForceDirectedGraphViewer` for interactive 2D **D3 `7.9.0`** multi-dimensional clustering; `CytoscapeGraphViewer` for **Cytoscape.js `3.30.4`** compound physics &amp; neighborhood spotlight; `ThreeDimensionalForceGraphViewer` for **3D Force Graph `1.77.0`** WebGL stratified layers; and `ModelListingViewer` for tabular/JSON catalog output), with built-in **Font Awesome 6 Free** (`icon = "fa-solid fa-database"`) and custom webfont icon stylesheet (`canvas { iconFont = "https://..." }`) support.
- **`veritas-dsl-antlr`**: Keyword-free ANTLR4 `.vrt` parser, fault-tolerant semantic analyzer (`VeritasCompiler`, `VeritasEngine`), cross-file `import` resolution (`SourceResolver`), `SymbolTable`, and Levenshtein `"Did you mean ...?"` quick fixes.
- **`veritas-cli`**: Standalone shaded CLI executable (`validate` and `render`) compiling `.vrt` workspaces to interactive HTML.
- **`veritas-lsp`**: Standalone shaded LSP stdio server powered by LSP4J providing:
  - Compiler-backed semantic highlighting (`textDocument/semanticTokens/full`) for structural keywords, user-declared element/relation kinds, elements, views, themes, properties, strings, numbers, operators, and comments
  - Live syntax &amp; semantic diagnostics (`UNKNOWN_ELEMENT_KIND`, `UNKNOWN_RELATION_KIND`, `UNKNOWN_ELEMENT_REF`, `INVALID_NESTING`, `DUPLICATE_ELEMENT_ID`, `IMPORT_NOT_FOUND`, `UNKNOWN_THEME`, `UNKNOWN_VIEWER`)
  - Quick-fix code actions (`Replace with '...'`)
  - Context-aware completions, hover documentation, cross-file go-to-definition, and document symbols

## Quick Start (Build, Validate &amp; Render HTML)

Build all modules, run tests, and package the standalone CLI and LSP JARs:

```bash
mvn clean package
```

Validate `.vrt` example workspaces:

```bash
java -jar veritas-cli/target/veritas-cli-0.1.0-SNAPSHOT.jar validate \
  examples/commerce/views.vrt \
  examples/orders-flow/orders.vrt \
  examples/layout-showcase/showcase.vrt
```

Render all examples into `docs/` (for GitHub Pages and local browsing):

```bash
./render-examples.sh
```

Or render an individual interactive multi-view HTML file (open the generated file in any browser):

```bash
java -jar veritas-cli/target/veritas-cli-0.1.0-SNAPSHOT.jar render \
  examples/commerce/views.vrt \
  --out demo-out/commerce.html
```

Or render a single view from separate model and views files:

```bash
java -jar veritas-cli/target/veritas-cli-0.1.0-SNAPSHOT.jar render \
  examples/commerce/model.vrt \
  --views examples/commerce/views.vrt \
  --view landscape \
  --out demo-out/landscape.html
```

## Example `.vrt` Syntax

Any bare word—including Java keywords such as `package`, `class`, `interface`, `enum`—can be declared as an element or relation kind without keyword collisions (`examples/orders-flow/orders.vrt`):

```vrt
model "Orders Control & Data Flow" {
    vocabulary code_and_data {
        kind package { allows class, interface, enum }
        kind class
        kind interface
        kind enum
        kind table [storage]

        relation calls [control-flow]
        relation reads [data-flow]
    }

    package pkg-orders "com.acme.orders" {
        class ctrl "CheckoutController.java" { owner = "orders-team" }
        class svc "OrderService.java" [critical] { tech = "Java 25" }
    }

    table orders-tbl "db.orders" [pii] { retentionDays = 365 }

    ctrl -> svc : calls "submitOrder()"
    svc <- orders-tbl : reads "ResultSet<Order>"
}
```

Modular multi-file modeling (`vocabulary.vrt`, `model.vrt`, `views.vrt`) is supported via `import "..."`; see [`examples/commerce/`](examples/commerce/views.vrt).

## IntelliJ IDEA Setup (LSP4IJ)

1. Build the shaded LSP server JAR:
   ```bash
   mvn clean package
   ```
2. Install the **LSP4IJ** plugin in IntelliJ IDEA (`Settings -> Plugins -> Marketplace -> LSP4IJ`).
3. Associate `*.vrt` as a file type (or map file pattern `*.vrt` directly in LSP4IJ).
4. Configure a new User Defined Language Server under `Settings -> Languages & Frameworks -> Language Servers -> +`:
   - **Name**: `Veritas`
   - **Command**:
     ```text
     java -jar /path/to/Veritas/veritas-lsp/target/veritas-lsp-0.1.0-SNAPSHOT.jar
     ```
   - **File name patterns**: `*.vrt`
   - **Language Id**: `veritas`
5. Open any `.vrt` file (e.g., `examples/commerce/model.vrt`) to get compiler-backed semantic highlighting, live red squiggles, Alt+Enter quick fixes, auto-completion, hover, document outline, and cross-file Ctrl+Click navigation.
