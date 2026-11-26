# grrrrreat

An extensible, Structurizr-inspired hierarchical graph modeling &amp; HTML/CSS/JS visualization engine implemented in **pure Java 25**, paired with a keyword-free **ANTLR4 `.grr` DSL**, a standalone **CLI**, and a compiler-backed **Language Server Protocol (LSP)** server.

## Live Interactive Previews

- [Examples Index](https://thestacktracewhisperer.github.io/Veritas/)
- [Acme Commerce Platform (4 views)](https://thestacktracewhisperer.github.io/Veritas/commerce.html)
- [Orders Control &amp; Data Flow (3 views)](https://thestacktracewhisperer.github.io/Veritas/orders-flow.html)

## Architecture

Multi-module Java 25 Maven reactor:

- **`grrrrreat-core`**: Zero-runtime-dependency graph modeling core:
  - `grrrrreat.model`: Generic hierarchical graph (`Model`, `Element`, `Relationship`), custom user-defined domain vocabularies (`grrrrreat.model.vocabulary`), and validation with exact source spans (`grrrrreat.model.validation`). No built-in C4 assumptions—every element and relation kind is user-defined.
  - `grrrrreat.view`: Declarative `ViewSpecification`, themes/rules (`grrrrreat.view.style`), and `ViewProjector` (`grrrrreat.view.projection`) resolving ancestor hierarchies, neighbor expansion, and implied relationship roll-ups.
  - `grrrrreat.extension`: Extensibility SPI (`ModelExtension`, `ViewExtension`, `ViewTransform`, `ImpliedRelationshipStrategy`).
  - `grrrrreat.render`: Pluggable `HtmlViewer` SPI + `HtmlRenderer` + built-in viewers (`grrrrreat.render.viewer.ElkGraphViewer` using pinned **ELK.js `0.13.0`** from jsDelivr CDN with animated flow edges, and `ModelListingViewer` for inspectable tabular/JSON output), with built-in **Font Awesome 6 Free** (`icon = "fa-solid fa-database"`) and custom webfont icon stylesheet (`canvas { iconFont = "https://..." }`) support integrated across ELK nodes/clusters, the Model Listing view, and the Inspector.
- **`grrrrreat-dsl-antlr`**: Keyword-free ANTLR4 `.grr` parser, fault-tolerant semantic analyzer (`GrrrrreatCompiler`, `GrrrrreatEngine`), cross-file `import` resolution (`SourceResolver`), `SymbolTable`, and Levenshtein `"Did you mean ...?"` quick fixes.
- **`grrrrreat-cli`**: Standalone shaded CLI executable (`validate` and `render`) compiling `.grr` workspaces to interactive HTML.
- **`grrrrreat-lsp`**: Standalone shaded LSP stdio server powered by LSP4J providing:
  - Compiler-backed semantic highlighting (`textDocument/semanticTokens/full`) for structural keywords, user-declared element/relation kinds, elements, views, themes, properties, strings, numbers, operators, and comments
  - Live syntax &amp; semantic diagnostics (`UNKNOWN_ELEMENT_KIND`, `UNKNOWN_RELATION_KIND`, `UNKNOWN_ELEMENT_REF`, `INVALID_NESTING`, `DUPLICATE_ELEMENT_ID`, `IMPORT_NOT_FOUND`, `UNKNOWN_THEME`, `UNKNOWN_VIEWER`)
  - Quick-fix code actions (`Replace with '...'`)
  - Context-aware completions, hover documentation, cross-file go-to-definition, and document symbols

## Quick Start (Build, Validate &amp; Render HTML)

Build all modules, run tests, and package the standalone CLI and LSP JARs:

```bash
mvn clean package
```

Validate `.grr` example workspaces:

```bash
java -jar grrrrreat-cli/target/grrrrreat-cli-0.1.0-SNAPSHOT.jar validate \
  examples/commerce/views.grr \
  examples/orders-flow/orders.grr
```

Render all examples into `docs/` (for GitHub Pages and local browsing):

```bash
./render-examples.sh
```

Or render an individual interactive multi-view HTML file (open the generated file in any browser):

```bash
java -jar grrrrreat-cli/target/grrrrreat-cli-0.1.0-SNAPSHOT.jar render \
  examples/commerce/views.grr \
  --out demo-out/commerce.html
```

Or render a single view from separate model and views files:

```bash
java -jar grrrrreat-cli/target/grrrrreat-cli-0.1.0-SNAPSHOT.jar render \
  examples/commerce/model.grr \
  --views examples/commerce/views.grr \
  --view landscape \
  --out demo-out/landscape.html
```

## Example `.grr` Syntax

Any bare word—including Java keywords such as `package`, `class`, `interface`, `enum`—can be declared as an element or relation kind without keyword collisions (`examples/orders-flow/orders.grr`):

```grr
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

Modular multi-file modeling (`vocabulary.grr`, `model.grr`, `views.grr`) is supported via `import "..."`; see [`examples/commerce/`](examples/commerce/views.grr).

## IntelliJ IDEA Setup (LSP4IJ)

1. Build the shaded LSP server JAR:
   ```bash
   mvn clean package
   ```
2. Install the **LSP4IJ** plugin in IntelliJ IDEA (`Settings -> Plugins -> Marketplace -> LSP4IJ`).
3. Associate `*.grr` as a file type (or map file pattern `*.grr` directly in LSP4IJ).
4. Configure a new User Defined Language Server under `Settings -> Languages & Frameworks -> Language Servers -> +`:
   - **Name**: `grrrrreat`
   - **Command**:
     ```text
     java -jar /path/to/grrrrreat/grrrrreat-lsp/target/grrrrreat-lsp-0.1.0-SNAPSHOT.jar
     ```
   - **File name patterns**: `*.grr`
   - **Language Id**: `grrrrreat`
5. Open any `.grr` file (e.g., `examples/commerce/model.grr`) to get compiler-backed semantic highlighting, live red squiggles, Alt+Enter quick fixes, auto-completion, hover, document outline, and cross-file Ctrl+Click navigation.
