package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class EmailTakenException extends ApiException {

    EmailTakenException() {
        super(HttpStatus.CONFLICT, "EMAIL_TAKEN", "Email đã có tài khoản",
                "Email này đã có tài khoản. Hãy đăng nhập hoặc dùng email khác");
    }
}
