package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class InvalidPermissionException extends ApiException {

    InvalidPermissionException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_PERMISSION", "Quyền chưa đúng",
                "Chỉ cấp thêm được các quyền có sẵn, và chỉ cho nhân viên");
    }
}
