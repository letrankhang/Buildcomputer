package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class InvalidOtpException extends ApiException {

    InvalidOtpException() {
        super(HttpStatus.BAD_REQUEST, "OTP_INVALID", "Mã không dùng được",
                "Mã không đúng hoặc đã hết hạn. Hãy kiểm tra lại hoặc yêu cầu mã mới");
    }
}
