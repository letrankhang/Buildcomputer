package com.buildpc.invoice.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class EInvoiceException extends ApiException {

    private EInvoiceException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static EInvoiceException notFound() {
        return new EInvoiceException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy hóa đơn này");
    }

    static EInvoiceException conflict(String code, String detail) {
        return new EInvoiceException(HttpStatus.CONFLICT, code, "Không thực hiện được", detail);
    }

    static EInvoiceException unavailable() {
        return new EInvoiceException(HttpStatus.SERVICE_UNAVAILABLE, "INVOICE_PROVIDER_UNAVAILABLE",
                "Chưa tải được hóa đơn", "Nhà cung cấp hóa đơn đang gián đoạn, vui lòng thử lại sau");
    }
}
