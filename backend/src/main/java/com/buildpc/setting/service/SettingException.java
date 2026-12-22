package com.buildpc.setting.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class SettingException extends ApiException {

    SettingException(String detail) {
        super(HttpStatus.BAD_REQUEST, "BANK_INCOMPLETE", "Dữ liệu chưa đúng", detail);
    }
}
