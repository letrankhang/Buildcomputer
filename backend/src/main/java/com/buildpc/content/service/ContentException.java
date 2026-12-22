package com.buildpc.content.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class ContentException extends ApiException {

    private ContentException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static ContentException notFound(String what) {
        return new ContentException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy " + what);
    }

    static ContentException invalid(String code, String detail) {
        return new ContentException(HttpStatus.BAD_REQUEST, code, "Dữ liệu chưa hợp lệ", detail);
    }

    static ContentException slugTaken() {
        return new ContentException(HttpStatus.CONFLICT, "TITLE_TAKEN", "Không thực hiện được",
                "Đã có bài viết với tiêu đề này. Hãy đổi tiêu đề");
    }
}
