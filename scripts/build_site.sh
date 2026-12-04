#!/usr/bin/env bash
# Build the Java engine, regenerate demo/public/data/suite.json with it, build the static site.
set -euo pipefail
cd "$(dirname "$0")/.."
./gradlew installDist --no-daemon -q
./build/install/behaviordiff/bin/behaviordiff suite --output demo/public/data/suite.json --metrics
(cd demo && npm ci --no-audit --no-fund && npm run build)
