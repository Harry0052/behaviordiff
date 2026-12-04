WITH order_lines AS (
  SELECT o.order_id, o.destination, o.amount_cents,
         COUNT(r.reservation_id) AS line_count, SUM(r.quantity) AS item_count
  FROM orders o JOIN reservations r ON r.order_id = o.order_id
  GROUP BY o.order_id
), ranked AS (
  SELECT order_id, destination, amount_cents, line_count, item_count,
         RANK() OVER (PARTITION BY destination ORDER BY amount_cents DESC) AS rank_in_destination,
         SUM(amount_cents) OVER (PARTITION BY destination ORDER BY amount_cents DESC, order_id
                                 ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS running_cents,
         SUM(amount_cents) OVER (PARTITION BY destination) AS destination_cents
  FROM order_lines
)
SELECT order_id, destination, amount_cents, line_count, item_count,
       rank_in_destination, running_cents, destination_cents
FROM ranked
ORDER BY destination, rank_in_destination, order_id
