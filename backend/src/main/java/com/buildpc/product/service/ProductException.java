package com.buildpc.product.service;

import java.util.List;

import com.buildpc.common.exception.ApiException;
import com.buildpc.common.exception.FieldErrorItem;
import org.springframework.http.HttpStatus;

class ProductException extends ApiException {

    private final List<FieldErrorItem> errors;

    private ProductException(HttpStatus status, String code, String title, String detail,
            List<FieldErrorItem> errors) {
        super(status, code, title, detail);
        this.errors = errors;
    }

    static ProductException notFound(String what) {
        return new ProductException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy " + what,
                List.of());
    }

    static ProductException conflict(String code, String detail) {
        return new ProductException(HttpStatus.CONFLICT, code, "Không thực hiện được", detail, List.of());
    }

    static ProductException invalid(List<FieldErrorItem> errors) {
        return new ProductException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Dữ liệu chưa hợp lệ",
                "Vui lòng kiểm tra lại các trường được báo lỗi", errors);
    }

    @Override
    public List<FieldErrorItem> errors() {
        return errors;
    }
}
