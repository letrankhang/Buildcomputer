package com.buildpc.builder.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class BuilderException extends ApiException {

    private BuilderException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static BuilderException invalid(String detail) {
        return new BuilderException(HttpStatus.BAD_REQUEST, "BUILD_INVALID", "Dữ liệu chưa đúng", detail);
    }

    static BuilderException notFound() {
        return new BuilderException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy",
                "Không tìm thấy cấu hình này");
    }

    static BuilderException conflict(String code, String detail) {
        return new BuilderException(HttpStatus.CONFLICT, code, "Chưa thực hiện được", detail);
    }
}
