package com.buildpc.shop.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class ShopException extends ApiException {

    private ShopException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static ShopException notFound(String what) {
        return new ShopException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy " + what);
    }

    static ShopException conflict(String code, String detail) {
        return new ShopException(HttpStatus.CONFLICT, code, "Không thực hiện được", detail);
    }
}
