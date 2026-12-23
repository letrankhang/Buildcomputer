package com.buildpc.chat.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SendMessageRequest(@NotNull UUID clientKey,
        @NotBlank(message = "Nhập tin nhắn") @Size(max = 2000, message = "Tối đa 2000 ký tự") String content) {
}
