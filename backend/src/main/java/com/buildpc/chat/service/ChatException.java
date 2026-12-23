package com.buildpc.chat.service;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpStatus;

class ChatException extends ApiException {

    private ChatException(HttpStatus status, String code, String detail) {
        super(status, code, status == HttpStatus.NOT_FOUND ? "Không tìm thấy" : "Chưa gửi được", detail);
    }

    static ChatException notFound() {
        return new ChatException(HttpStatus.NOT_FOUND, "CHAT_NOT_FOUND", "Cuộc chat này không tồn tại");
    }

    static ChatException taken(String assignee) {
        return new ChatException(HttpStatus.CONFLICT, "CHAT_TAKEN",
                assignee + " đang trả lời khách này. Bấm Nhận trả lời nếu bạn muốn thay");
    }
}
