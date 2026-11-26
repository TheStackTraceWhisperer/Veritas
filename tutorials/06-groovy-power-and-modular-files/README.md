# Lesson 06: Groovy Power & Modular Files

Because models and views are real Groovy scripts, you don't have to copy-paste repetitive blocks or squeeze everything into one file.

## What to notice
- `vocab.groovy` defines a reusable vocabulary imported via `includeVocabulary 'vocab.groovy'`.
- `shared-infra.groovy` defines shared infrastructure nodes included via `include 'shared-infra.groovy'`.
- `model.groovy` uses a Groovy list + `.each { ... }` loop and a helper closure to generate matching service + database pairs consistently.
- `views.groovy` loops over `model.elementsOfKind('service')` to auto-generate one focused neighbor view per service.

## Run
```bash
java -cp "target/classes:$(cat target/cp.txt)" grrrrreat.demo.DemoRunner tutorials/06-groovy-power-and-modular-files/render.groovy --out demo-out/06
```
