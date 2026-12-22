package com.buildpc.contact.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class ContactException extends ApiException {

    ContactException() {
        super(HttpStatus.CONFLICT, "ALREADY_HANDLED", "Không thực hiện được",
                "Liên hệ này đã được xử lý hoặc không còn. Hãy tải lại trang");
    }
}
