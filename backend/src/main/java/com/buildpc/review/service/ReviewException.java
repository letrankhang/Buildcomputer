package com.buildpc.review.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class ReviewException extends ApiException {

    private ReviewException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static ReviewException notFound(String what) {
        return new ReviewException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy " + what);
    }

    static ReviewException repeated() {
        return new ReviewException(HttpStatus.CONFLICT, "ALREADY_REVIEWED", "Không thực hiện được",
                "Bạn đã đánh giá sản phẩm này trong đơn hàng rồi");
    }
}
