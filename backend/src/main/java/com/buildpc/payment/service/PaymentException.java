package com.buildpc.payment.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class PaymentException extends ApiException {

    private PaymentException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static PaymentException unknownGateway() {
        return new PaymentException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy",
                "Không tìm thấy cổng thanh toán này");
    }

    static PaymentException wrongSignature() {
        return new PaymentException(HttpStatus.BAD_REQUEST, "SIGNATURE_INVALID", "Yêu cầu bị từ chối",
                "Chữ ký không hợp lệ");
    }
}
