# grrrrreat Tutorials

A step-by-step tutorial series starting from a 2-node graph and building up to multi-zoom software architecture, caller-callee vs. data-flow modeling, modular Groovy files, and model validation rules.

Every lesson has the same 3 Groovy files:
- `model.groovy` — *what exists* and how things connect
- `views.groovy` — *how to slice, filter, and style* the model into diagrams (or raw model tables)
- `render.groovy` — driver script that links them and writes `index.html`

## Lessons

| Lesson | Concept Introduced |
| --- | --- |
| [01-hello-graph](./01-hello-graph/README.md) | 2 nodes, 1 edge, zero vocabulary, minimal view & driver |
| [02-your-own-vocabulary](./02-your-own-vocabulary/README.md) | Custom `elementKind` & `relationKind`, tags, props, forward refs, `viewer 'model'` |
| [03-styling-and-themes](./03-styling-and-themes/README.md) | Themes, shapes, style cascade, label formatters, animated flow lines |
| [04-nesting-and-zoom](./04-nesting-and-zoom/README.md) | Hierarchical containment, standalone nodes, implied roll-up, flat vs. nested views |
| [05-caller-callee-vs-data-flow](./05-caller-callee-vs-data-flow/README.md) | Separating control-flow and data-flow on the same components, tables, caches, topics, files |
| [06-groovy-power-and-modular-files](./06-groovy-power-and-modular-files/README.md) | Splitting `vocab.groovy` & `shared-infra.groovy`, loops, dynamic views |
| [07-validation-and-rules](./07-validation-and-rules/README.md) | Nesting constraints (`allows`) and custom `validate { ... }` rules |

## Running Any Lesson

Build the classpath once from the project root, then run any lesson's `render.groovy`:

```bash
mvn -q -pl grrrrreat-dsl-groovy -am package -DskipTests dependency:build-classpath -Dmdep.outputFile=target/cp.txt
java -cp "grrrrreat-core/target/classes:grrrrreat-dsl-groovy/target/classes:$(cat grrrrreat-dsl-groovy/target/cp.txt)" grrrrreat.demo.DemoRunner tutorials/01-hello-graph/render.groovy --out demo-out/01
```

Open `demo-out/01/index.html` in your browser.
