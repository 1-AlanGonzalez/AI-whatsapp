CREATE TABLE payments (
                          id BIGSERIAL PRIMARY KEY,
                          order_id BIGINT NOT NULL REFERENCES orders(id),
                          preference_id VARCHAR(100) NOT NULL UNIQUE,
                          checkout_url TEXT NOT NULL,
                          payment_id VARCHAR(100) UNIQUE,
                          status VARCHAR(30) NOT NULL,
                          created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_payments_order_id ON payments(order_id);
