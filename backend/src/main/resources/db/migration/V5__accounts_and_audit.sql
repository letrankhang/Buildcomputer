ALTER TABLE app_user ADD COLUMN locked_at timestamptz;

ALTER TABLE permission ADD COLUMN name varchar(100) NOT NULL;

-- Added to the permissions of the role, never taken away from them.
CREATE TABLE user_permission (
    user_id       bigint NOT NULL REFERENCES app_user,
    permission_id bigint NOT NULL REFERENCES permission,
    PRIMARY KEY (user_id, permission_id)
);

INSERT INTO permission (code, name) VALUES
    ('user:manage', 'Quản lý tài khoản và quyền'),
    ('audit:read',  'Xem nhật ký hệ thống');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r, permission p
 WHERE r.code = 'ADMIN' AND p.code IN ('user:manage', 'audit:read');

-- No foreign keys: the log outlives what it describes.
CREATE TABLE audit_log (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor_id     bigint       NOT NULL,
    actor_email  varchar(254) NOT NULL,
    action       varchar(64)  NOT NULL,
    target_type  varchar(32)  NOT NULL,
    target_id    varchar(64)  NOT NULL,
    target_label varchar(254) NOT NULL,
    before_data  jsonb,
    after_data   jsonb,
    ip           varchar(45)  NOT NULL,
    created_at   timestamptz  NOT NULL
);

CREATE INDEX idx_audit_log_created ON audit_log (created_at DESC, id DESC);
CREATE INDEX idx_audit_log_actor ON audit_log (actor_id, created_at DESC);

CREATE FUNCTION refuse_audit_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only';
END
$$;

CREATE TRIGGER audit_log_append_only BEFORE UPDATE OR DELETE OR TRUNCATE ON audit_log
    FOR EACH STATEMENT EXECUTE FUNCTION refuse_audit_change();
