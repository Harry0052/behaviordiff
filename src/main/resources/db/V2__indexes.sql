-- V2: the cancellation path deletes and joins reservations by order_id (quantity makes the
-- item-count lookup a covering-index read), and the
-- analytics query groups orders by destination. Each index serves a named query.
CREATE INDEX idx_reservations_order_id ON reservations (order_id, quantity);
CREATE INDEX idx_orders_destination ON orders (destination, amount_cents);
