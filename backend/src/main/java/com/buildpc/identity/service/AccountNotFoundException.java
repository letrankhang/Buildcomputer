package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class AccountNotFoundException extends ApiException {

    AccountNotFoundException() {
        super(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Không tìm thấy", "Không tìm thấy tài khoản này");
    }
}
