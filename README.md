# BehaviorDiff

[![Live demo](https://img.shields.io/badge/live%20demo-open-1f5fd1)](https://harry0052.github.io/behaviordiff/)
[![CI](https://github.com/Harry0052/behaviordiff/actions/workflows/ci.yml/badge.svg)](https://github.com/Harry0052/behaviordiff/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/license-MIT-green)](LICENSE)
[![Release](https://img.shields.io/github/v/release/Harry0052/behaviordiff)](https://github.com/Harry0052/behaviordiff/releases)
[![Coverage](https://img.shields.io/endpoint?url=https://harry0052.github.io/behaviordiff/badges/coverage.json)](https://github.com/Harry0052/behaviordiff/actions/workflows/deploy-demo.yml)

**Live demo: <https://harry0052.github.io/behaviordiff/>**

Compare the database writes and outbound effects of two local builds of a demo shop while they replay the same
order cancellation, and see the earliest changed step, before/after rows and missing or duplicated effects.

![BehaviorDiff live demo](docs/assets/demo.png)

## Features

- Each build gets its own in-memory SQLite database from the same seed, a fixed clock, a deterministic id
  generator and in-process shipping and email sinks.
- Typed report: earliest changed step, row before/after values, effect multiplicity with causes, byte-stable canonical JSON.
- Real data: the demo seeds 40 real invoices from UCI Online Retail and replays six documented mutations plus an
  identical-build control on every one: 240 of 240 detected, 0 of 40 control changes.
- Skills: normalized schema with migrations and indexes ([docs/DATABASE.md](docs/DATABASE.md)), CTE and window-function SQL
  with `EXPLAIN QUERY PLAN`, a parallel suite runner ([docs/CONCURRENCY.md](docs/CONCURRENCY.md)), structured logs and metrics.

## Quickstart

```bash
git clone https://github.com/Harry0052/behaviordiff.git && cd behaviordiff
make demo        # Java engine regenerates the reports, builds the site, serves it (DEMO_PORT, default 4173)
```

Needs Java 21, Node 22 and Python 3 (only for `make fetch-data`).

## Architecture

```mermaid
flowchart LR
  J[Journey] --> V[JourneyValidator] --> G[RunGate] --> B[Two ShopBuilds<br/>SQLite + sinks]
  S[Real seed + migrations] --> B
  B --> O[Observations] --> D[DiffEngine] --> R[Canonical JSON report]
  R --> C[CLI: validate / compare / demo / suite]
  C --> W[suite.json] --> U[Static demo site]
```

More in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Usage examples

```bash
./gradlew installDist --no-daemon
./build/install/behaviordiff/bin/behaviordiff suite --output out/suite.json --threads 4 --metrics
```

Sample output (stdout, then stderr JSON-lines with one run id per invocation; recorded in this repository's build):

```text
orders=40 mutationsDetected=240/240 controlChanges=0/40
behaviordiff_comparisons_total 280
behaviordiff_status_changes_total 240
behaviordiff_status_identical_total 40
{"ts":"2026-12-04T00:27:21.540110869Z","runId":"35566306745449c6","event":"comparison","case":"duplicate-cancel","status":"changes","durationMs":137,"order":"536366"}
```

## Tests

```bash
make lint            # Spotless / google-java-format
make test            # 35 JUnit tests + JaCoCo (line coverage 86.4%)
make e2e             # builds the site, runs Playwright on the local build; BASE_URL=<url> runs it against the live site
make fetch-data      # re-derive the real seed from the checksum-pinned dataset
```

## Tech stack

Java 21, Gradle, picocli, sqlite-jdbc, Jackson, JUnit 5/6, JaCoCo; demo: Vite, TypeScript, Playwright. Choices: [docs/foundation.md](docs/foundation.md).

## Roadmap

More actions and tables behind the same contract, a second real dataset, and approval workflows for reviewed changes.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md). Changes: [CHANGELOG.md](CHANGELOG.md).

## CLI reference

### Requirements

Tested on Linux x86_64 with Java 21. You need:

- Java 21 on `PATH`. The build does not download a JDK.
- Git

The Gradle wrapper downloads Gradle 9.9.2 from `services.gradle.org` the first
time. After that, the demo does not fetch remote data. sqlite-jdbc brings its
own SQLite library.

### Install the CLI

```bash
git clone https://github.com/Harry0052/behaviordiff.git
cd behaviordiff
./gradlew installDist --no-daemon
```

### CLI demo (single synthetic order)

```bash
./build/install/behaviordiff/bin/behaviordiff demo --case duplicate-cancel
```

Exit code 1 is the expected result: the builds differ. The text names step
`cancel-order`, reservation `R-1` retained by `duplicate-cancel`, and shipping
effect `ship-cancel:O-1` with counts 1 and 2. Amounts are integer USD cents.
Quantity is an item count. The limitation printed with the finding is the
coverage limit: only this journey and the configured tables and sinks.

The canonical JSON report is written to `out/duplicate-cancel.json`. It is
separate from the text. A recorded copy is
[docs/examples/duplicate-cancel.json](docs/examples/duplicate-cancel.json).
The hand calculation is
[fixtures/oracle/duplicate-cancel.md](fixtures/oracle/duplicate-cancel.md).

The identical control exits 0:

```bash
./build/install/behaviordiff/bin/behaviordiff demo --case identical-control
```

Its report is `out/identical-control.json` and its status is `identical`.

### Checks and options

```bash
./gradlew check --no-daemon
```

`check` runs Spotless, the compiler, and the tests. Validation notes, the
measured runtime, and the six-case result are in
[docs/validation.md](docs/validation.md).

Approve one documented field without hiding anything else:

```bash
./build/install/behaviordiff/bin/behaviordiff demo \
  --case volatile-destination --approve orders.destination
```

A bad fixture or an incomplete setup does not claim coverage:

```bash
./build/install/behaviordiff/bin/behaviordiff demo --case not-a-case
./build/install/behaviordiff/bin/behaviordiff validate fixtures/journeys/malformed.invalid.json
./build/install/behaviordiff/bin/behaviordiff demo --case partial-tables
```

Exit codes: 0 identical or fully approved, 1 unapproved changes, 2 incomplete
observation, 3 rejected input or setup. `--help` lists `validate`, `compare`,
and `demo`.

### Fixtures and data

The live demo and `suite` command run on 40 real invoices from UCI Online Retail (see
[docs/data-sources.md](docs/data-sources.md)). The CLI `demo --case` commands use a small authored
fixture (`seed-cancel-o1`) whose journeys, seed and oracles are under the MIT license and synthetic. They contain no production records, credentials,
or personal information. Checksums and dependency coordinates are in
[fixtures/manifest.json](fixtures/manifest.json). The field contract is
[docs/data-contract.md](docs/data-contract.md).

### Package

```bash
./gradlew distZip --no-daemon
```

The zip is `build/distributions/behaviordiff-0.2.0.zip`. It contains the
application jar, including the seed SQL, and the runtime jars. It does not
contain test reports or the Gradle cache.

## License and attribution

[MIT](LICENSE). Dependencies: [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and [NOTICE](NOTICE). Data: UCI Online Retail, CC BY 4.0.
