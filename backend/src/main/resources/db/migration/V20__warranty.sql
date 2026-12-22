-- An order may be paid back in parts, one product at a time.
ALTER TABLE refund DROP CONSTRAINT refund_order_id_key;
CREATE INDEX idx_refund_order ON refund (order_id);

-- What a customer received, one row for each serial. Goods without a serial share a row.
CREATE TABLE warranty_item (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_code     varchar(16)  NOT NULL,
    user_id        bigint       NOT NULL REFERENCES app_user,
    phone          varchar(20)  NOT NULL,
    document_id    bigint       NOT NULL REFERENCES stock_document,
    variant_id     bigint       NOT NULL REFERENCES product_variant,
    name           varchar(320) NOT NULL,
    serial         varchar(64),
    quantity       int          NOT NULL CHECK (quantity > 0),
    unit_paid      bigint CHECK (unit_paid >= 0),
    sold_on        date         NOT NULL,
    warranty_until date,
    active         boolean      NOT NULL DEFAULT true,
    replaces       bigint REFERENCES warranty_item,
    CHECK (serial IS NULL OR quantity = 1)
);

CREATE INDEX idx_warranty_item_order ON warranty_item (order_code);
CREATE INDEX idx_warranty_item_user ON warranty_item (user_id);
CREATE INDEX idx_warranty_item_serial ON warranty_item (serial);
CREATE INDEX idx_warranty_item_phone ON warranty_item (phone);
CREATE INDEX idx_warranty_item_document ON warranty_item (document_id);
CREATE INDEX idx_warranty_item_variant ON warranty_item (variant_id);
CREATE INDEX idx_warranty_item_replaces ON warranty_item (replaces);

CREATE TABLE warranty_ticket (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_id     bigint        NOT NULL REFERENCES warranty_item,
    kind        varchar(16)   NOT NULL CHECK (kind IN ('WARRANTY', 'RETURN')),
    cause       varchar(16) CHECK (cause IN ('DEFECT', 'WRONG_ITEM')),
    status      varchar(16)   NOT NULL CHECK (status IN ('RECEIVED', 'PROCESSING', 'DONE', 'REJECTED')),
    quantity    int           NOT NULL CHECK (quantity > 0),
    description varchar(2000) NOT NULL,
    result      varchar(1000) NOT NULL DEFAULT '',
    goods_back  boolean       NOT NULL DEFAULT false,
    created_at  timestamptz   NOT NULL,
    CHECK ((kind = 'RETURN') = (cause IS NOT NULL))
);

CREATE UNIQUE INDEX uq_warranty_ticket_open ON warranty_ticket (item_id) WHERE status IN ('RECEIVED', 'PROCESSING');
CREATE INDEX idx_warranty_ticket_item ON warranty_ticket (item_id);
CREATE INDEX idx_warranty_ticket_status ON warranty_ticket (status, id DESC);

CREATE TABLE warranty_photo (
    id        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ticket_id bigint      NOT NULL REFERENCES warranty_ticket,
    file_key  varchar(36) NOT NULL UNIQUE
);

CREATE INDEX idx_warranty_photo_ticket ON warranty_photo (ticket_id);

CREATE TABLE repair_log (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ticket_id  bigint        NOT NULL REFERENCES warranty_ticket,
    note       varchar(1000) NOT NULL,
    created_by varchar(254)  NOT NULL,
    created_at timestamptz   NOT NULL
);

CREATE INDEX idx_repair_log_ticket ON repair_log (ticket_id);

INSERT INTO permission (code, name) VALUES
    ('warranty:read', 'Xem phiếu bảo hành, đổi trả'),
    ('warranty:process', 'Xử lý phiếu bảo hành, đổi trả');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p
    ON r.code IN ('ADMIN', 'SALES', 'TECHNICIAN') AND p.code IN ('warranty:read', 'warranty:process')
    OR r.code = 'WAREHOUSE' AND p.code = 'warranty:read';
