package com.buildpc.chat.dto;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record ChatMessage(@NotNull Long id, @NotNull UUID clientKey, @NotNull Boolean fromShop, String author,
        @NotNull String content, @NotNull Instant sentAt) {

    public ChatMessage withoutAuthor() {
        return new ChatMessage(id, clientKey, fromShop, null, content, sentAt);
    }
}
