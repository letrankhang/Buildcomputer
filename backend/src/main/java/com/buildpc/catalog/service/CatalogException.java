package com.buildpc.catalog.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class CatalogException extends ApiException {

    private CatalogException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static CatalogException notFound(String what) {
        return new CatalogException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy " + what);
    }

    static CatalogException conflict(String code, String detail) {
        return new CatalogException(HttpStatus.CONFLICT, code, "Không thực hiện được", detail);
    }

    static CatalogException slugTaken() {
        return conflict("SLUG_TAKEN", "Đường dẫn này đã được dùng. Hãy nhập đường dẫn khác");
    }

    static CatalogException invalid(String code, String detail) {
        return new CatalogException(HttpStatus.BAD_REQUEST, code, "Dữ liệu chưa hợp lệ", detail);
    }
}
