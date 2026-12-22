CREATE TABLE daily_sales (
    day        date   NOT NULL,
    variant_id bigint NOT NULL REFERENCES product_variant,
    quantity   int    NOT NULL CHECK (quantity > 0),
    revenue    bigint NOT NULL CHECK (revenue >= 0),
    PRIMARY KEY (day, variant_id)
);

INSERT INTO daily_sales (day, variant_id, quantity, revenue)
SELECT (o.completed_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date, i.variant_id, sum(i.quantity),
       sum(i.unit_price * i.quantity - i.discount)
  FROM orders o JOIN order_item i ON i.order_id = o.id
 WHERE o.status = 'COMPLETED'
 GROUP BY 1, 2;

CREATE INDEX idx_orders_user_completed ON orders (user_id, completed_at) WHERE status = 'COMPLETED';
