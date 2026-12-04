#!/usr/bin/env bash
# Fetch the UCI "Online Retail" workbook into data/raw/ and verify its SHA-256.
# Tries the canonical UCI archive first, then a commit-pinned GitHub mirror.
# Both routes must produce the same pinned SHA-256 for "Online Retail.xlsx".
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=data/raw
FILE="$OUT/Online Retail.xlsx"
SHA=43465a06f2ccf7c8b5bd2892bc7defb52f97487934fe93b16ae4c3936424676d
CANONICAL=https://archive.ics.uci.edu/static/public/352/online+retail.zip
MIRROR=https://raw.githubusercontent.com/AlyMohamedEq/Market-Basket-Analysis-with-Apriori/3e9e27ad9f159e280035785dc8c1cb0ffa4e7c1e/Online%20Retail.xlsx

verify() { [ -f "$FILE" ] && [ "$(sha256sum "$FILE" | cut -d' ' -f1)" = "$SHA" ]; }
mkdir -p "$OUT"
if verify; then echo "already present, checksum ok"; exit 0; fi

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
if curl -fsSL --retry 2 -m 120 -o "$tmp/o.zip" "$CANONICAL" 2>/dev/null \
   && python3 -I -c "import zipfile,sys; zipfile.ZipFile(sys.argv[1]).extract('Online Retail.xlsx', sys.argv[2])" "$tmp/o.zip" "$tmp" 2>/dev/null; then
  mv "$tmp/Online Retail.xlsx" "$FILE"; echo "source: canonical UCI archive"
else
  echo "canonical source unreachable, using pinned mirror"
  curl -fsSL --retry 3 -m 300 -o "$FILE" "$MIRROR"; echo "source: pinned GitHub mirror"
fi
verify || { echo "SHA-256 mismatch, expected $SHA" >&2; rm -f "$FILE"; exit 1; }
echo "ok: sha256 $SHA"
