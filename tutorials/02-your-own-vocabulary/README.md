# Lesson 02: Your Own Vocabulary

Instead of repeating `element('service', ...)`, declare your own `vocabulary` so your element and relation kinds become first-class DSL verbs (`service(...)`, `database(...)`, `calls(...)`).

## What to notice
- `vocabulary('app-vocab')` defines `elementKind`s and `relationKind`s tailored to your domain.
- Elements can carry `description`, `tags`, and arbitrary key-value `props`.
- Relationships can reference targets declared *later* in the file by string ID (`'audit-queue'`).
- In `views.groovy`, adding `viewer 'model'` gives you a raw table & JSON view of everything you modeled alongside the diagram.

## Run
```bash
java -cp "target/classes:$(cat target/cp.txt)" grrrrreat.demo.DemoRunner tutorials/02-your-own-vocabulary/render.groovy --out demo-out/02
```
