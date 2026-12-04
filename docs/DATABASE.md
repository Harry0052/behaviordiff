# Database design

Two observed tables, created by migrations in `src/main/resources/db/` and applied in order to every
build's private in-memory SQLite database.

```mermaid
erDiagram
  orders ||--o{ reservations : "order_id"
  orders {
    TEXT order_id PK
    TEXT status "CHECK placed or canceled"
    INTEGER amount_cents "CHECK >= 0"
    TEXT destination
    TEXT request_id "volatile, ignored by the comparator"
    TEXT note
  }
  reservations {
    TEXT reservation_id PK
    TEXT order_id FK
    TEXT sku
    INTEGER quantity "CHECK > 0"
  }
```

- `V1__schema.sql`: tables, primary keys, CHECK constraints, the foreign key.
- `V2__indexes.sql`: `idx_reservations_order_id (order_id, quantity)` serves the cancellation delete, the
  join in the analytics query and the item-count lookup as a covering index;
  `idx_orders_destination (destination, amount_cents)` serves per-destination ranking.

## Analytical SQL

`src/main/resources/sql/destination_ranking.sql` uses a CTE and three window functions (`RANK`, running
`SUM ... ROWS BETWEEN`, partition `SUM`). `SeedAnalyticsTest` checks its totals against values parsed from the
seed file without SQLite.

## EXPLAIN QUERY PLAN: one optimized query

`items_per_order_slow.sql` (correlated subquery summing quantity per order), plans as recorded by the suite
(`demo/public/data/suite.json`, shown on the demo page):

| Schema | Plan for the subquery |
|---|---|
| V1 only | `SCAN r` |
| V1 + V2 | `SEARCH r USING COVERING INDEX idx_reservations_order_id (order_id=?)` |

At 134 reservation rows no timing difference is claimed; the evidence is the plan change, asserted in
`SeedAnalyticsTest.indexTurnsTheCorrelatedLookupIntoACoveringSearch`.
