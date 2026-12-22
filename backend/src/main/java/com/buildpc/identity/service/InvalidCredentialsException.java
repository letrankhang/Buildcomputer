package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class InvalidCredentialsException extends ApiException {

    InvalidCredentialsException() {
        super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Không đăng nhập được", "Email hoặc mật khẩu chưa đúng");
    }
}
