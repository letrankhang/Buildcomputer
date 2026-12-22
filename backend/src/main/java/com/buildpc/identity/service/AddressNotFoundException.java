package com.buildpc.identity.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class AddressNotFoundException extends ApiException {

    AddressNotFoundException() {
        super(HttpStatus.NOT_FOUND, "ADDRESS_NOT_FOUND", "Không tìm thấy", "Không tìm thấy địa chỉ này");
    }
}
