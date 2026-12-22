CREATE TABLE pc_build (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- Empty for the builds behind templates.
    user_id    bigint REFERENCES app_user,
    name       varchar(100) NOT NULL,
    share_code varchar(16) UNIQUE,
    created_at timestamptz  NOT NULL,
    updated_at timestamptz  NOT NULL
);

CREATE INDEX idx_pc_build_user ON pc_build (user_id, id DESC);

CREATE TABLE pc_build_item (
    build_id   bigint      NOT NULL REFERENCES pc_build ON DELETE CASCADE,
    variant_id bigint      NOT NULL REFERENCES product_variant,
    slot       varchar(16) NOT NULL,
    quantity   int         NOT NULL CHECK (quantity BETWEEN 1 AND 8),
    -- What the customer saw, only used to say that a price has changed.
    seen_price bigint      NOT NULL,
    PRIMARY KEY (build_id, variant_id)
);

CREATE INDEX idx_pc_build_item_variant ON pc_build_item (variant_id);

CREATE TABLE build_template (
    build_id bigint PRIMARY KEY REFERENCES pc_build ON DELETE CASCADE,
    purpose  varchar(16) NOT NULL,
    active   boolean     NOT NULL
);
