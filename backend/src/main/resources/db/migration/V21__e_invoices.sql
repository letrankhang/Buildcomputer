CREATE TABLE e_invoice (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_code  varchar(16) NOT NULL,
    user_id     bigint      NOT NULL REFERENCES app_user,
    kind        varchar(16) NOT NULL CHECK (kind IN ('ORIGINAL', 'ADJUSTMENT')),
    refund_id   bigint UNIQUE REFERENCES refund,
    amount      bigint      NOT NULL,
    -- The provider knows an invoice by this key, so asking twice does not make two.
    request_key uuid        NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    status      varchar(16) NOT NULL CHECK (status IN ('PENDING', 'ISSUED', 'FAILED')),
    number      varchar(64) UNIQUE,
    issued_at   timestamptz,
    error       varchar(500) NOT NULL DEFAULT '',
    busy_until  timestamptz,
    created_at  timestamptz NOT NULL,
    CHECK ((kind = 'ADJUSTMENT') = (refund_id IS NOT NULL)),
    CHECK ((status = 'ISSUED') = (number IS NOT NULL AND issued_at IS NOT NULL))
);

CREATE UNIQUE INDEX uq_e_invoice_original ON e_invoice (order_code) WHERE kind = 'ORIGINAL';
CREATE INDEX idx_e_invoice_order ON e_invoice (order_code);
CREATE INDEX idx_e_invoice_user ON e_invoice (user_id);
CREATE INDEX idx_e_invoice_status ON e_invoice (status, id DESC);

INSERT INTO permission (code, name) VALUES
    ('invoice:read', 'Xem hóa đơn điện tử'),
    ('invoice:retry', 'Gửi lại hóa đơn điện tử');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p
    ON r.code IN ('ADMIN', 'SALES') AND p.code IN ('invoice:read', 'invoice:retry');
