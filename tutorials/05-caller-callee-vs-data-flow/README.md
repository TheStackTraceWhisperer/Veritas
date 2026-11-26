# Lesson 05: Caller-Callee vs. Data Flow in One Model

Software often has two overlapping graphs on the exact same components:
1. **Caller-Callee (control flow)**: who invokes whom (`CheckoutController` -> `OrderService` -> `OrderRepository` -> `orders` table).
2. **Data Flow**: which direction data actually travels — often the *reverse* of a read call (`orders` table -> `OrderRepository` -> `OrderService` -> `CsvExporter` -> `daily_orders.csv`).

## What to notice
- In `model.groovy`, `calls` is tagged `'control-flow'`, while `reads`, `writes`, `streams`, and `exports` are tagged `'data-flow'`.
- In `views.groovy`, `filterEdges { r -> r.hasTag('control-flow') }` and `filterEdges { r -> r.hasTag('data-flow') }` project two completely different views from the same nodes, plus a `combined` view showing both planes together in distinct colors.
- In `data-flow`, `animateEdges true` turns on moving flow dashes so data direction is unmistakable; in `combined`, only `data-flow` edges animate by default, and you can switch `Flow: Styled / All / Off` in the toolbar.

## Run
```bash
java -cp "target/classes:$(cat target/cp.txt)" grrrrreat.demo.DemoRunner tutorials/05-caller-callee-vs-data-flow/render.groovy --out demo-out/05
```
