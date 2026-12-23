package com.buildpc.chat.dto;

import jakarta.validation.constraints.NotNull;

public record ReadRequest(@NotNull Long messageId) {
}
