package com.buildpc.shipping.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class ShippingException extends ApiException {

    private ShippingException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static ShippingException notServed() {
        return new ShippingException(HttpStatus.CONFLICT, "SHIPPING_UNAVAILABLE", "Chưa giao tới khu vực này",
                "Cửa hàng chưa giao tới tỉnh thành này. Vui lòng liên hệ cửa hàng để được hỗ trợ");
    }

    static ShippingException unknownCarrier() {
        return new ShippingException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy",
                "Không tìm thấy hãng vận chuyển này");
    }

    static ShippingException wrongSignature() {
        return new ShippingException(HttpStatus.BAD_REQUEST, "SIGNATURE_INVALID", "Yêu cầu bị từ chối",
                "Chữ ký không hợp lệ");
    }

    static ShippingException repeated() {
        return new ShippingException(HttpStatus.BAD_REQUEST, "PROVINCE_REPEATED", "Dữ liệu chưa hợp lệ",
                "Mỗi tỉnh thành chỉ có một mức phí");
    }
}
