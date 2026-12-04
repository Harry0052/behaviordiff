-- V1: observed tables. Amounts are integer minor currency units, quantities item counts.
CREATE TABLE orders (
  order_id TEXT PRIMARY KEY,
  status TEXT NOT NULL CHECK (status IN ('placed', 'canceled')),
  amount_cents INTEGER NOT NULL CHECK (amount_cents >= 0),
  destination TEXT NOT NULL,
  request_id TEXT NOT NULL,
  note TEXT
);

CREATE TABLE reservations (
  reservation_id TEXT PRIMARY KEY,
  order_id TEXT NOT NULL REFERENCES orders (order_id),
  sku TEXT NOT NULL,
  quantity INTEGER NOT NULL CHECK (quantity > 0)
);
