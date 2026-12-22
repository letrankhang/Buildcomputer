package com.buildpc.builder.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class BuilderException extends ApiException {

    BuilderException(String detail) {
        super(HttpStatus.BAD_REQUEST, "BUILD_INVALID", "Dữ liệu chưa đúng", detail);
    }
}
