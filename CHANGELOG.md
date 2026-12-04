# Changelog

## 0.2.0 - 2026-12-04

- Live demo on GitHub Pages: precomputed reports from the Java engine, explorable by order and mutation case.
- Real data: seed of 40 UCI Online Retail invoices (CC BY 4.0) with checksum-pinned fetch and derivation scripts.
- `suite` command: six mutations plus an identical control over every order (240/240 detected, 0/40 control changes),
  run in parallel with byte-identical output.
- Schema migrations with constraints and indexes; window-function analytics with `EXPLAIN QUERY PLAN`.
- Structured JSON-lines logs with run ids and a metrics summary.
- JaCoCo coverage, deploy and release workflows, Dependabot, issue and PR templates, third-party notices.
- Journey order ids accept six-digit invoice numbers; seeds `seed-cancel-o1` and `online-retail`.

## 0.1.0

First release candidate.

- Compare two checked-in demo-shop builds on the synthetic `cancel-o1` journey.
- Report the earliest changed step, row before and after values, and effect
  multiplicity for in-process shipping and email sinks.
- Ignore volatile `requestId` values, reject unknown actions, unobserved
  tables, and external sinks, and keep canonical JSON byte-stable.
- `behaviordiff demo --case duplicate-cancel` is the supported fixture demo.
