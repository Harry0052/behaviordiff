# Foundation research

Checked 2026-12-04 with `gh api search/repositories` (stars, last push, licence as reported by GitHub).

| Need | Chosen | Evidence | Why | Rejected |
|---|---|---|---|---|
| CLI | picocli 4.7.7 | remkop/picocli, 5462 stars, pushed 2026-08-16, Apache-2.0 | Annotation-driven subcommands, exit-code mapping, no reflection config needed on the JVM | Hand-rolled argument parsing (more code, worse help output) |
| Embedded SQL | xerial sqlite-jdbc 3.54.1.0 | xerial/sqlite-jdbc, 3307 stars, pushed 2026-12-01, Apache-2.0 | Bundles SQLite natives, in-memory databases give each build a disposable store; supports window functions and `EXPLAIN QUERY PLAN` | H2/Derby (different planner, would not show SQLite index use) |
| Tests | JUnit Jupiter 6.1.3 | Maven Central, EPL-2.0 | Already in the repo; no extra assertion library is needed for the exact comparisons used | AssertJ (assertj/assertj, 2851 stars, Apache-2.0): fine, but adds a dependency for no new capability here |
| Container tests | Testcontainers (not adopted) | testcontainers/testcontainers-java, 8779 stars, MIT | Not needed: the shop runs in-process on in-memory SQLite, so Docker would add cost without coverage | n/a |
| Build | Gradle 9.9.2 wrapper, Spotless + google-java-format, JaCoCo 0.8.14 | Maven Central / Gradle plugin portal | Dependency locking is already on; JaCoCo gives the coverage number for the badge | Maven (migration with no gain) |
| Data | UCI Online Retail | see `docs/data-sources.md` | Real e-commerce invoices with product codes, quantities, prices, country | Authored rows (not real); Sakila/Chinook/pagila (sample databases, not transaction logs from a real shop) |
| Related prior art | javers/javers (1576 stars, Apache-2.0) | Object-graph diffing library | Compares Java objects in one JVM; it does not replay a journey against two builds with database snapshots and effect sinks, so it is reference only | n/a |

Nothing else was adopted. The comparator, canonical JSON writer, effect recorder and run gate are
project code because no maintained library found does journey replay with effect multiplicity.
