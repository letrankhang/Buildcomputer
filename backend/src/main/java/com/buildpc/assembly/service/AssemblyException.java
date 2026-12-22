package com.buildpc.assembly.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class AssemblyException extends ApiException {

    private AssemblyException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static AssemblyException notFound() {
        return new AssemblyException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy",
                "Không tìm thấy phiếu lắp ráp này");
    }

    static AssemblyException conflict(String code, String detail) {
        return new AssemblyException(HttpStatus.CONFLICT, code, "Không thực hiện được", detail);
    }

    static AssemblyException wrongStatus() {
        return conflict("TICKET_STATUS", "Trạng thái phiếu không cho phép việc này. Vui lòng tải lại trang");
    }
}
