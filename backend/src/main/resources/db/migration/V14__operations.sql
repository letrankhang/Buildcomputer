ALTER TABLE orders ADD COLUMN completed_at timestamptz;

UPDATE orders o SET completed_at = h.changed_at
  FROM order_status_history h WHERE h.order_id = o.id AND h.status = 'COMPLETED';

CREATE INDEX idx_orders_completed ON orders (completed_at) WHERE status = 'COMPLETED';

-- One row only.
CREATE TABLE store_setting (
    id             int PRIMARY KEY CHECK (id = 1),
    name           varchar(100) NOT NULL,
    hotline        varchar(20)  NOT NULL,
    email          varchar(254) NOT NULL,
    address        varchar(300) NOT NULL,
    bank_name      varchar(100) NOT NULL,
    bank_account   varchar(30)  NOT NULL,
    bank_owner     varchar(100) NOT NULL,
    transfer_hours int          NOT NULL CHECK (transfer_hours BETWEEN 1 AND 168),
    version        int          NOT NULL
);

INSERT INTO store_setting VALUES (1, 'Buildcomputer', '', '', '', '', '', '', 24, 0);

-- Written by the backup script, read by the monitoring.
CREATE TABLE backup_run (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    finished_at timestamptz NOT NULL DEFAULT now()
);

INSERT INTO permission (code, name) VALUES
    ('report:view',    'Xem tổng quan và doanh thu'),
    ('settings:write', 'Sửa thông tin cửa hàng');

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id FROM role r JOIN permission p ON p.code IN ('report:view', 'settings:write') WHERE r.code = 'ADMIN';
