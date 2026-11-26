# Lesson 01: Hello Graph

The smallest possible model: **two nodes** and **one edge**, with no vocabulary or styling yet.

## What to notice
- `model('Hello Graph') { ... }` creates the graph.
- `element(kind, id, name)` creates a node when you haven't defined a custom vocabulary yet.
- `app >> db` connects two nodes with a default `relatesTo` arrow.
- `views.groovy` is completely separate from `model.groovy`: `includeAll()` shows everything in the model.

## Run
```bash
java -cp "target/classes:$(cat target/cp.txt)" grrrrreat.demo.DemoRunner tutorials/01-hello-graph/render.groovy --out demo-out/01
```
