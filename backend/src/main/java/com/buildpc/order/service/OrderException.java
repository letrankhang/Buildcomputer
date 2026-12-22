package com.buildpc.order.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class OrderException extends ApiException {

    private OrderException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static OrderException notFound(String what) {
        return new OrderException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy " + what);
    }

    static OrderException conflict(String code, String detail) {
        return new OrderException(HttpStatus.CONFLICT, code, "Không thực hiện được", detail);
    }

    static OrderException wrongStatus() {
        return new OrderException(HttpStatus.CONFLICT, "ORDER_STATUS", "Không thực hiện được",
                "Trạng thái đơn không cho phép việc này. Vui lòng tải lại trang");
    }

    static OrderException keyReused() {
        return new OrderException(HttpStatus.UNPROCESSABLE_CONTENT, "IDEMPOTENCY_KEY_REUSED", "Yêu cầu bị từ chối",
                "Yêu cầu này đã được dùng cho một đơn khác. Vui lòng tải lại trang");
    }
}
