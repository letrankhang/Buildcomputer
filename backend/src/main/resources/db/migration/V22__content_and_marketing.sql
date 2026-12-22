CREATE TABLE article (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title        varchar(200) NOT NULL,
    slug         varchar(200) NOT NULL UNIQUE,
    summary      varchar(300) NOT NULL,
    content      text         NOT NULL,
    cover_key    varchar(64),
    published    boolean      NOT NULL,
    published_at timestamptz,
    created_at   timestamptz  NOT NULL,
    updated_at   timestamptz  NOT NULL,
    CHECK (NOT published OR published_at IS NOT NULL)
);

CREATE INDEX idx_article_published ON article (published_at DESC) WHERE published;

CREATE TABLE banner (
    id        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title     varchar(150) NOT NULL,
    link      varchar(300) NOT NULL,
    image_key varchar(64),
    position  int          NOT NULL,
    active    boolean      NOT NULL,
    starts_at timestamptz,
    ends_at   timestamptz,
    CHECK (ends_at > starts_at)
);

CREATE TABLE contact_message (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       varchar(100)  NOT NULL,
    email      varchar(254)  NOT NULL,
    phone      varchar(20)   NOT NULL,
    content    varchar(3000) NOT NULL,
    created_at timestamptz   NOT NULL,
    note       varchar(1000) NOT NULL DEFAULT '',
    handled_by varchar(254),
    handled_at timestamptz,
    CHECK ((handled_by IS NULL) = (handled_at IS NULL))
);

CREATE INDEX idx_contact_message_waiting ON contact_message (id) WHERE handled_at IS NULL;

CREATE TABLE marketing_consent (
    user_id      bigint PRIMARY KEY REFERENCES app_user ON DELETE CASCADE,
    token        uuid        NOT NULL UNIQUE DEFAULT gen_random_uuid(),
    granted_at   timestamptz NOT NULL,
    withdrawn_at timestamptz
);

CREATE TABLE email_campaign (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    subject    varchar(150)   NOT NULL,
    content    varchar(10000) NOT NULL,
    status     varchar(16)    NOT NULL CHECK (status IN ('DRAFT', 'SENDING', 'STOPPED', 'DONE')),
    created_at timestamptz    NOT NULL,
    started_at timestamptz
);

CREATE TABLE email_delivery (
    campaign_id bigint      NOT NULL REFERENCES email_campaign,
    user_id     bigint      NOT NULL REFERENCES app_user ON DELETE CASCADE,
    status      varchar(16) NOT NULL CHECK (status IN ('SENT', 'FAILED')),
    attempts    int         NOT NULL,
    PRIMARY KEY (campaign_id, user_id)
);

INSERT INTO permission (code, name) VALUES
    ('content:write', 'Viết bài và đăng banner'),
    ('contact:manage', 'Xử lý liên hệ của khách'),
    ('campaign:send', 'Gửi email khuyến mãi');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p
    ON (r.code = 'ADMIN' AND p.code IN ('content:write', 'contact:manage', 'campaign:send'))
    OR (r.code = 'CONTENT' AND p.code = 'content:write');
