package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class OwnAccountException extends ApiException {

    OwnAccountException() {
        super(HttpStatus.CONFLICT, "OWN_ACCOUNT", "Không thực hiện được",
                "Bạn không thể tự khóa hoặc tự đổi vai trò, quyền của mình");
    }
}
