package com.buildpc.warranty.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class WarrantyException extends ApiException {

    private WarrantyException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static WarrantyException notFound(String what) {
        return new WarrantyException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy " + what);
    }

    static WarrantyException conflict(String code, String detail) {
        return new WarrantyException(HttpStatus.CONFLICT, code, "Không thực hiện được", detail);
    }

    static WarrantyException invalid(String code, String detail) {
        return new WarrantyException(HttpStatus.BAD_REQUEST, code, "Dữ liệu chưa đúng", detail);
    }

    static WarrantyException wrongStatus() {
        return conflict("TICKET_STATUS", "Phiếu vừa đổi trạng thái hoặc không hợp với bước này. Hãy tải lại trang");
    }
}
