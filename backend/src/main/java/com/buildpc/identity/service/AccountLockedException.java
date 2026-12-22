package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class AccountLockedException extends ApiException {

    AccountLockedException() {
        super(HttpStatus.FORBIDDEN, "ACCOUNT_LOCKED", "Tài khoản bị khóa",
                "Tài khoản của bạn đã bị khóa. Vui lòng liên hệ cửa hàng");
    }
}
