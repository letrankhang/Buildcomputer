package com.buildpc.shop.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class ShopException extends ApiException {

    private ShopException(String detail) {
        super(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", detail);
    }

    static ShopException notFound(String what) {
        return new ShopException("Không tìm thấy " + what);
    }
}
