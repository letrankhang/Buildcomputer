-- One attempt to pay an order at a gateway. The gateway knows it by its id.
CREATE TABLE payment_session (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_code varchar(16) NOT NULL,
    provider   varchar(32) NOT NULL,
    amount     bigint      NOT NULL CHECK (amount > 0),
    finished   boolean     NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL,
    checked_at timestamptz
);

CREATE INDEX idx_payment_session_order ON payment_session (order_code);
CREATE INDEX idx_payment_session_waiting ON payment_session (created_at) WHERE NOT finished;

-- Every result a gateway sent, once.
CREATE TABLE payment_event (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    provider       varchar(32)  NOT NULL,
    transaction_id varchar(100) NOT NULL,
    session_id     bigint REFERENCES payment_session,
    amount         bigint       NOT NULL,
    outcome        varchar(16)  NOT NULL
        CHECK (outcome IN ('ACCEPTED', 'FAILED', 'WRONG_AMOUNT', 'EXTRA', 'UNKNOWN_ORDER')),
    received_at    timestamptz  NOT NULL,
    UNIQUE (provider, transaction_id)
);

CREATE INDEX idx_payment_event_session ON payment_event (session_id);
