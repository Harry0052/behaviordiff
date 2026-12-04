# BehaviorDiff

Java 21 / Gradle engine + Vite/TypeScript demo in `demo/`.

## Commands
- Install/build CLI: `./gradlew installDist --no-daemon` (binary `build/install/behaviordiff/bin/behaviordiff`)
- Lint: `./gradlew spotlessCheck` (fix: `spotlessApply`)
- Test + coverage: `./gradlew check` then `python3 scripts/coverage_pct.py`
- Real suite: `behaviordiff suite --output out/suite.json --metrics`
- Fetch data + rebuild seed: `make fetch-data` (checksum-pinned, writes `data/raw/`, gitignored)
- Demo build: `make demo-build` (engine regenerates `demo/public/data/suite.json`; never hand-edit it)
- Serve demo: `make demo`; e2e: `export DEMO_PORT=<n>; make e2e` (`BASE_URL` targets a live site)
- Screenshot: `make screenshot` -> `docs/assets/demo.png`
- Notices: `python3 scripts/third_party_notices.py` after build and `npm ci`

## Conventions
- Conventional Commits. Spotless (google-java-format) must pass; `-Werror` is on.
- Reports must stay byte-stable canonical JSON (`CanonicalJson`, integers only).
- Real data only in the demo: seeds come from `scripts/build_seed.py`; unit-test fixtures document their source.
- Injected mutations are code in `shop/Builds.java`; label them as such in docs and UI.
- Dependency locking is on: after changing dependencies run `./gradlew check --write-locks`.
- Never commit `data/raw/`, secrets or `.env` files.
