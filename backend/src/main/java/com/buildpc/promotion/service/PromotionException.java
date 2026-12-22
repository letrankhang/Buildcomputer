package com.buildpc.promotion.service;

import java.util.List;

import com.buildpc.common.exception.ApiException;
import com.buildpc.common.exception.FieldErrorItem;
import org.springframework.http.HttpStatus;

class PromotionException extends ApiException {

    private final List<FieldErrorItem> errors;

    private PromotionException(HttpStatus status, String code, String title, String detail,
            List<FieldErrorItem> errors) {
        super(status, code, title, detail);
        this.errors = errors;
    }

    static PromotionException notFound() {
        return new PromotionException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy",
                "Không tìm thấy khuyến mãi này", List.of());
    }

    static PromotionException conflict(String code, String detail) {
        return new PromotionException(HttpStatus.CONFLICT, code, "Không thực hiện được", detail, List.of());
    }

    static PromotionException invalid(String field, String message) {
        return new PromotionException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Dữ liệu chưa hợp lệ", message,
                List.of(new FieldErrorItem(field, message)));
    }

    @Override
    public List<FieldErrorItem> errors() {
        return errors;
    }
}
