package com.buildpc.chat.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record ChatSummary(@NotNull Long id, @NotNull String customerName, @NotNull String customerEmail,
        String assignee, @NotNull Boolean mine, @NotNull Boolean waiting, @NotNull String lastMessage,
        @NotNull Instant lastMessageAt) {
}
