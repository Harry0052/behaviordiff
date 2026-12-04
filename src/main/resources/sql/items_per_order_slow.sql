SELECT o.order_id,
       (SELECT SUM(r.quantity) FROM reservations r WHERE r.order_id = o.order_id) AS items
FROM orders o
ORDER BY o.order_id
