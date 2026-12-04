# Concurrency model

`Suite.run` executes 280 comparisons (40 orders x 7 cases) on a fixed thread pool (`--threads`, default 4).

- Shared-nothing: each comparison opens its own in-memory SQLite connections, deterministic id generator
  and effect sinks. There is no static mutable state in the engine.
- Ordering: results are written into a pre-sized list by job index, never appended in completion order, so
  the document is independent of scheduling.
- Locking: the only locks are the result-list write and the log stream (`synchronized`); metrics use `LongAdder`.
- Test: `SuiteTest.parallelRunsAreByteIdenticalToSequentialAndToEachOther` runs 1 thread once and 8 threads
  three times and compares SHA-256 of the canonical JSON. No data race detector exists for the JVM in this
  toolchain; the stress comparison is the evidence, not a proof.
