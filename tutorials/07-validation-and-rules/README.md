# Lesson 07: Model Validation & Governance Rules

As your model grows, you can make the vocabulary enforce architectural hygiene automatically so mistakes fail fast at load time.

## What to notice
- `allows 'module', 'table'` on `elementKind` restricts which child kinds can be nested inside a parent.
- `validate { el -> ... }` attaches custom Groovy validation rules right onto an `ElementKind`:
  - Every `service` must declare an `owner` property.
  - Any `datastore` tagged `'pii'` must declare a numeric `retentionDays` property.
- Try temporarily deleting `owner` or `retentionDays` in `model.groovy` and re-running to see the exact `ModelDslException` message.

## Run
```bash
java -cp "target/classes:$(cat target/cp.txt)" grrrrreat.demo.DemoRunner tutorials/07-validation-and-rules/render.groovy --out demo-out/07
```
