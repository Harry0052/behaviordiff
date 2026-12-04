# Data sources

| Source | License | Use | Attribution |
|---|---|---|---|
| UCI Machine Learning Repository, "Online Retail" (id 352), `Online Retail.xlsx`, 541,909 rows, 25,900 invoices | CC BY 4.0 (stated on the dataset page) | Seed for the demo shop: 40 real invoices become the `orders` and `reservations` rows | Chen, D. (2015). Online Retail [Dataset]. UCI Machine Learning Repository. https://archive.ics.uci.edu/dataset/352/online+retail |

## Reproducing the data

```bash
scripts/fetch_data.sh          # downloads to data/raw/ (gitignored) and verifies SHA-256
python3 -I scripts/build_seed.py   # writes the seed SQL and data/manifest/online-retail-seed.json
```

`fetch_data.sh` tries the canonical archive (`archive.ics.uci.edu/static/public/352/online+retail.zip`)
first, then a commit-pinned copy of the same workbook on GitHub
(`AlyMohamedEq/Market-Basket-Analysis-with-Apriori@3e9e27a`). Either way the workbook must have
SHA-256 `43465a06f2ccf7c8b5bd2892bc7defb52f97487934fe93b16ae4c3936424676d`. In the build
environment that produced this commit the canonical host was not reachable, so only the mirror path was exercised;
the checksum is the one of that mirror copy and was not compared with a file from the canonical host.

## Derivation

`build_seed.py` keeps invoices with a numeric number (no `C` cancellations), every line with a
customer id, quantity > 0, unit price > 0, a single country and distinct stock codes, 2 to 5 lines each. It takes
the first 25 United Kingdom and the first 15 other-country invoices in file order. Each invoice becomes
one `orders` row (`order_id` = invoice number, `destination` = country, `amount_cents` = sum of
quantity x unit price in pence, rounded half up) and one `reservations` row per line (`sku` = stock code).
Result: 40 orders, 134 reservations (`data/manifest/online-retail-seed.json`, seed SQL SHA-256 recorded there).
CI regenerates the seed from the pinned workbook and fails on any diff.

The dataset is in pounds sterling; the engine's field name `amountCents` therefore holds pence for this
seed. Customer ids and descriptions are not copied into the repository.

## What is not real

The two builds and their mutations (for example destination `dock-b`, a one-unit price change) are code in
this repository, injected to test the comparator. The demo labels them as such. No simulation is presented as data.
The older single-order fixture `seed-cancel-o1` is hand-authored and is used only by the unit tests and
`demo --case` commands.
