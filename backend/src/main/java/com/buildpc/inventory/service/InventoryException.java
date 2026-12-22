package com.buildpc.inventory.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class InventoryException extends ApiException {

    private InventoryException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static InventoryException notFound(String what) {
        return new InventoryException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy " + what);
    }

    static InventoryException conflict(String code, String detail) {
        return new InventoryException(HttpStatus.CONFLICT, code, "Không thực hiện được", detail);
    }

    static InventoryException invalid(String code, String detail) {
        return new InventoryException(HttpStatus.BAD_REQUEST, code, "Dữ liệu chưa hợp lệ", detail);
    }

    static InventoryException notEnough(String name, int available) {
        return conflict("STOCK_NOT_ENOUGH", name + " chỉ còn " + available + " sản phẩm");
    }
}
