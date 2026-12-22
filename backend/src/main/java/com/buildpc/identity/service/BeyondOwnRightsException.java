package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class BeyondOwnRightsException extends ApiException {

    BeyondOwnRightsException() {
        super(HttpStatus.FORBIDDEN, "BEYOND_OWN_RIGHTS", "Không có quyền",
                "Bạn không thể sửa tài khoản Admin hoặc cấp quyền mà bạn không có");
    }
}
