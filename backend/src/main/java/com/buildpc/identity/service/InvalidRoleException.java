package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class InvalidRoleException extends ApiException {

    InvalidRoleException() {
        super(HttpStatus.BAD_REQUEST, "INVALID_ROLE", "Vai trò chưa đúng",
                "Hãy chọn một vai trò phù hợp với tài khoản này");
    }
}
