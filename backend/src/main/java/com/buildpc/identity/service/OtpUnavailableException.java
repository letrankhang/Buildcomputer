package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class OtpUnavailableException extends ApiException {

    OtpUnavailableException() {
        super(HttpStatus.SERVICE_UNAVAILABLE, "OTP_UNAVAILABLE", "Chưa gửi được mã",
                "Hệ thống tạm thời chưa gửi được mã xác nhận, vui lòng thử lại sau ít phút");
    }
}
