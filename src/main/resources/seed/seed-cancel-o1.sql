INSERT INTO orders (order_id, status, amount_cents, destination, request_id, note)
VALUES ('O-1', 'placed', 2500, 'dock-a', 'req-seed', NULL);

INSERT INTO reservations (reservation_id, order_id, sku, quantity)
VALUES ('R-1', 'O-1', 'SKU-1', 1);
