package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidSessionException extends ApiException {

    InvalidSessionException() {
        super(HttpStatus.UNAUTHORIZED, "SESSION_EXPIRED", "Phiên đã kết thúc", "Vui lòng đăng nhập lại");
    }
}
