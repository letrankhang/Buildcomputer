package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class TooManyAddressesException extends ApiException {

    TooManyAddressesException(int limit) {
        super(HttpStatus.CONFLICT, "TOO_MANY_ADDRESSES", "Sổ địa chỉ đã đầy",
                "Sổ địa chỉ chứa tối đa " + limit + " địa chỉ. Hãy xóa bớt một địa chỉ cũ");
    }
}
