package com.buildpc.marketing.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class MarketingException extends ApiException {

    private MarketingException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static MarketingException notFound(String what) {
        return new MarketingException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy " + what);
    }

    static MarketingException wrongStatus() {
        return new MarketingException(HttpStatus.CONFLICT, "WRONG_STATUS", "Không thực hiện được",
                "Trạng thái email vừa thay đổi. Hãy tải lại trang");
    }
}
