# Lesson 04: Nesting, Zoom Levels & Optional Containment

This is the core idea behind modeling at multiple levels of detail in **one model**:
- Elements *can* be nested (`system` -> `container` -> `component`, `database` -> `table`), OR live standalone at root level (`topic`, `cache`).
- A view decides how deep to zoom and whether to draw the surrounding container boxes.

## What to notice
- `system-level` selects only `system`, `topic`, and `cache`, with `impliedRelationships true`. Edges wired between deep `component`s and `table`s automatically roll up to the visible `system`s!
- `zoom-orders` uses `scope 'orders-system', depth: 2` + `includeNeighbors depth: 1` to show containers and components inside `orders-system` plus immediate external neighbors.
- `zoom-both-systems` composes multiple `scope` directives (`scope 'orders-system', depth: 2` and `scope 'billing-system', depth: 2`) alongside `includeNeighbors depth: 1` to expand both systems and their shared infrastructure together.
- `flat-components` selects only leaf `component`, `table`, `topic`, and `cache` nodes *without* their parent containers (`system`, `container`, `database`) — showing that containment in the model never forces container boxes in every view (since `Orders Database` is modeled as a `database` wrapper around the `orders` `table`).

## Run
```bash
java -cp "target/classes:$(cat target/cp.txt)" grrrrreat.demo.DemoRunner tutorials/04-nesting-and-zoom/render.groovy --out demo-out/04
```
