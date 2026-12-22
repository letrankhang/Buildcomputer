CREATE TABLE wishlist_item (
    user_id    bigint      NOT NULL REFERENCES app_user,
    product_id bigint      NOT NULL REFERENCES product ON DELETE CASCADE,
    created_at timestamptz NOT NULL,
    PRIMARY KEY (user_id, product_id)
);

CREATE INDEX idx_wishlist_item_product ON wishlist_item (product_id);

-- One right to review for each line of a completed order.
CREATE TABLE review_eligibility (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_code varchar(16) NOT NULL,
    variant_id bigint      NOT NULL REFERENCES product_variant,
    product_id bigint      NOT NULL REFERENCES product,
    user_id    bigint      NOT NULL REFERENCES app_user,
    UNIQUE (order_code, variant_id)
);

CREATE INDEX idx_review_eligibility_user ON review_eligibility (user_id);
CREATE INDEX idx_review_eligibility_variant ON review_eligibility (variant_id);
CREATE INDEX idx_review_eligibility_product ON review_eligibility (product_id);

CREATE TABLE review (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    eligibility_id bigint        NOT NULL UNIQUE REFERENCES review_eligibility,
    product_id     bigint        NOT NULL REFERENCES product,
    author         varchar(150)  NOT NULL,
    rating         int           NOT NULL CHECK (rating BETWEEN 1 AND 5),
    content        varchar(2000) NOT NULL,
    status         varchar(16)   NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'HIDDEN')),
    created_at     timestamptz   NOT NULL,
    reply          varchar(2000),
    replied_at     timestamptz
);

CREATE INDEX idx_review_product ON review (product_id, id DESC) WHERE status = 'APPROVED';
CREATE INDEX idx_review_status ON review (status, id DESC);

-- Orders completed before reviews existed count too.
INSERT INTO review_eligibility (order_code, variant_id, product_id, user_id)
SELECT o.code, i.variant_id, v.product_id, o.user_id
  FROM orders o JOIN order_item i ON i.order_id = o.id JOIN product_variant v ON v.id = i.variant_id
 WHERE o.status = 'COMPLETED';

INSERT INTO permission (code, name) VALUES
    ('review:moderate', 'Duyệt và ẩn đánh giá'),
    ('review:reply', 'Trả lời đánh giá');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p
    ON r.code IN ('ADMIN', 'SALES') AND p.code IN ('review:moderate', 'review:reply');
