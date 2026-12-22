package com.buildpc.report.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class ReportException extends ApiException {

    ReportException(String detail) {
        super(HttpStatus.BAD_REQUEST, "PERIOD_INVALID", "Dữ liệu chưa đúng", detail);
    }
}
