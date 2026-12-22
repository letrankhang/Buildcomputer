CREATE TABLE promotion (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind       varchar(16)  NOT NULL CHECK (kind IN ('COUPON', 'FLASH_SALE', 'COMBO')),
    name       varchar(150) NOT NULL,
    starts_at  timestamptz  NOT NULL,
    ends_at    timestamptz  NOT NULL,
    active     boolean      NOT NULL,
    created_at timestamptz  NOT NULL,
    CHECK (starts_at < ends_at)
);

CREATE TABLE coupon (
    promotion_id      bigint PRIMARY KEY REFERENCES promotion,
    code              varchar(32) NOT NULL UNIQUE,
    percent           int CHECK (percent BETWEEN 1 AND 100),
    amount            bigint CHECK (amount > 0),
    max_discount      bigint CHECK (max_discount > 0),
    min_order         bigint      NOT NULL CHECK (min_order >= 0),
    scope             varchar(16) NOT NULL CHECK (scope IN ('ORDER', 'PRODUCT', 'CATEGORY')),
    -- Variants or categories, by scope.
    target_ids        bigint[]    NOT NULL,
    total_uses        int CHECK (total_uses > 0),
    uses_per_customer int CHECK (uses_per_customer > 0),
    used              int         NOT NULL DEFAULT 0 CHECK (used >= 0),
    CHECK (num_nonnulls(percent, amount) = 1),
    CHECK (total_uses IS NULL OR used <= total_uses)
);

CREATE TABLE coupon_usage (
    order_code   varchar(16) PRIMARY KEY,
    promotion_id bigint      NOT NULL REFERENCES coupon,
    user_id      bigint      NOT NULL REFERENCES app_user,
    used_at      timestamptz NOT NULL
);

CREATE INDEX idx_coupon_usage_customer ON coupon_usage (promotion_id, user_id);
CREATE INDEX idx_coupon_usage_user ON coupon_usage (user_id);

CREATE TABLE flash_sale_item (
    promotion_id bigint NOT NULL REFERENCES promotion,
    variant_id   bigint NOT NULL REFERENCES product_variant,
    price        bigint NOT NULL CHECK (price > 0),
    quantity     int    NOT NULL,
    sold         int    NOT NULL DEFAULT 0,
    PRIMARY KEY (promotion_id, variant_id),
    CHECK (sold BETWEEN 0 AND quantity)
);

CREATE INDEX idx_flash_sale_item_variant ON flash_sale_item (variant_id);

CREATE TABLE flash_sale_use (
    order_code   varchar(16) NOT NULL,
    variant_id   bigint      NOT NULL,
    promotion_id bigint      NOT NULL,
    quantity     int         NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_code, variant_id),
    FOREIGN KEY (promotion_id, variant_id) REFERENCES flash_sale_item
);

CREATE TABLE combo (
    promotion_id bigint PRIMARY KEY REFERENCES promotion,
    -- Off the price of one complete set.
    discount     bigint NOT NULL CHECK (discount > 0)
);

CREATE TABLE combo_item (
    promotion_id bigint NOT NULL REFERENCES combo,
    variant_id   bigint NOT NULL REFERENCES product_variant,
    quantity     int    NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (promotion_id, variant_id)
);

CREATE INDEX idx_combo_item_variant ON combo_item (variant_id);

-- What the customer was promised, as it was named then.
ALTER TABLE orders ADD COLUMN discounts jsonb NOT NULL DEFAULT '[]';
-- Share of the discounts, so that one returned product can be paid back exactly.
ALTER TABLE order_item ADD COLUMN discount bigint NOT NULL DEFAULT 0
    CHECK (discount BETWEEN 0 AND unit_price * quantity);

INSERT INTO permission (code, name) VALUES ('promotion:write', 'Quản lý khuyến mãi');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON r.code = 'ADMIN' AND p.code = 'promotion:write';
