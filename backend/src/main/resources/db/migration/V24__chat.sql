CREATE TABLE chat_conversation (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id          bigint      NOT NULL UNIQUE REFERENCES app_user,
    assignee         varchar(254),
    waiting          boolean     NOT NULL DEFAULT false,
    last_message_at  timestamptz NOT NULL,
    customer_read_id bigint      NOT NULL DEFAULT 0
);

CREATE INDEX idx_chat_conversation_waiting ON chat_conversation (last_message_at) WHERE waiting;

-- author is the employee who answered, and empty for the customer.
CREATE TABLE chat_message (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_id bigint        NOT NULL REFERENCES chat_conversation,
    client_key      uuid          NOT NULL,
    author          varchar(254),
    content         varchar(2000) NOT NULL,
    created_at      timestamptz   NOT NULL,
    UNIQUE (conversation_id, client_key)
);

CREATE INDEX idx_chat_message_latest ON chat_message (conversation_id, id DESC);

INSERT INTO permission (code, name) VALUES ('chat:reply', 'Trả lời chat của khách');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r, permission p WHERE r.code IN ('ADMIN', 'SALES') AND p.code = 'chat:reply';
