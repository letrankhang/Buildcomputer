package com.buildpc.image.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class ImageException extends ApiException {

    private ImageException(HttpStatus status, String code, String title, String detail) {
        super(status, code, title, detail);
    }

    static ImageException notAnImage() {
        return new ImageException(HttpStatus.BAD_REQUEST, "NOT_AN_IMAGE", "Không đọc được ảnh",
                "Tệp này không phải ảnh JPEG hoặc PNG");
    }

    static ImageException tooLarge() {
        return new ImageException(HttpStatus.BAD_REQUEST, "IMAGE_TOO_LARGE", "Ảnh quá lớn",
                "Ảnh có tối đa 25 triệu điểm ảnh. Hãy thu nhỏ rồi tải lại");
    }

    static ImageException notFound() {
        return new ImageException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy", "Không tìm thấy ảnh này");
    }

    static ImageException unavailable() {
        return new ImageException(HttpStatus.SERVICE_UNAVAILABLE, "IMAGE_STORE_UNAVAILABLE", "Kho ảnh đang gián đoạn",
                "Chưa lưu hoặc đọc được ảnh, vui lòng thử lại sau");
    }
}
