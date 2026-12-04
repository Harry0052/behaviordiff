# Architecture

```mermaid
flowchart LR
  J[journey JSON / generated per order] --> V[JourneyValidator<br/>contract]
  S[seed SQL<br/>real UCI invoices] --> B
  M[db migrations] --> B
  V --> G[RunGate<br/>tables, sinks]
  G --> B[ShopBuild adapters<br/>in-memory SQLite + sinks]
  B --> O[Observation<br/>snapshots + effects]
  O --> D[DiffEngine<br/>typed comparator]
  D --> R[Report<br/>canonical JSON]
  R --> C[CLI: validate / compare / demo / suite]
  C --> W[demo/public/data/suite.json]
  W --> U[Static demo site<br/>Vite + TypeScript]
  C -. JSON-lines logs, metrics .-> L[stderr / stdout]
```

Packages under `src/main/java/dev/behaviordiff/`: `contract` (journey validation, error categories),
`shop` (checked-in builds, SQLite adapter, run gate, effects), `compare` (comparator, report),
`report` (canonical JSON, text), `suite` (parallel runner), `analytics` (SQL), `obs` (run log, metrics),
`cli` (picocli commands). The comparator has no UI dependency. The demo site only reads precomputed JSON,
which `scripts/build_site.sh` regenerates with the Java engine on every build. Details: `docs/DATABASE.md`,
`docs/CONCURRENCY.md`, `docs/project-contract.md`, `docs/data-contract.md`.
