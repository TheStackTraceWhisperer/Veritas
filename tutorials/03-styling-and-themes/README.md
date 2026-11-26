# Lesson 03: Styling, Themes & Animated Flow Lines

Visual styling lives strictly in `views.groovy`, never in `model.groovy`. That lets you recolor, reshape, and relabel the same model for different audiences.

## What to notice
- `styles { ... }` (or named `theme('...')`) defines cascading rules ordered from general to specific:
  `default` < `kind` < `tag` < predicate closure `{ el -> ... }` < `id` < view-local overrides.
- `shape` supports `'rounded'`, `'box'`, `'cylinder'`, `'hexagon'`, `'diamond'`, `'pill'`, and `'person'`.
- `nodeLabel` / `edgeLabel` formatters let you inject `props` (like `tech` or `protocol`) into labels.
- `edgeStyle(tag: 'async') { animated true }` animates async flow lines by default, and the **Flow** button in the HTML toolbar toggles `Flow: Styled / All / Off` live.

## Run
```bash
java -cp "target/classes:$(cat target/cp.txt)" grrrrreat.demo.DemoRunner tutorials/03-styling-and-themes/render.groovy --out demo-out/03
```
