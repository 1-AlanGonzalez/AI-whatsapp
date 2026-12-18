CREATE TABLE IF NOT EXISTS orders (
                        id         BIGSERIAL PRIMARY KEY,
                        status     VARCHAR(20)   NOT NULL,
                        total      NUMERIC(12,2) NOT NULL DEFAULT 0,
                        created_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS order_items (
                             id           BIGSERIAL PRIMARY KEY,
                             order_id     BIGINT        NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
                             product_id   BIGINT        NOT NULL,
                             product_name VARCHAR(255)  NOT NULL,
                             unit_price   NUMERIC(12,2) NOT NULL,
                             quantity     INT           NOT NULL CHECK (quantity > 0),
                             subtotal     NUMERIC(12,2) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_order_items_order_id ON order_items(order_id);