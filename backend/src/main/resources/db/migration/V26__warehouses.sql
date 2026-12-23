ALTER TABLE warehouse ADD COLUMN address varchar(300) NOT NULL DEFAULT '';
CREATE UNIQUE INDEX idx_warehouse_name ON warehouse (lower(name));

ALTER TABLE stock_document ADD COLUMN to_warehouse_id bigint REFERENCES warehouse;
ALTER TABLE stock_document DROP CONSTRAINT stock_document_type_check;
ALTER TABLE stock_document ADD CONSTRAINT stock_document_type_check
    CHECK (type IN ('RECEIPT', 'ISSUE', 'STOCKTAKE', 'RETURN', 'TRANSFER'));
ALTER TABLE stock_document ADD CONSTRAINT stock_document_transfer_check
    CHECK ((type = 'TRANSFER') = (to_warehouse_id IS NOT NULL) AND to_warehouse_id IS DISTINCT FROM warehouse_id);
CREATE INDEX idx_stock_document_to_warehouse ON stock_document (to_warehouse_id);

UPDATE permission SET name = 'Lập phiếu nhập, xuất, kiểm kê, chuyển kho' WHERE code = 'stock:write';
UPDATE permission SET name = 'Duyệt phiếu kho, thêm và sửa kho' WHERE code = 'stock:approve';
