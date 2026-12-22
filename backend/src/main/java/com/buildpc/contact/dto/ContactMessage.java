package com.buildpc.contact.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record ContactMessage(@NotNull Long id, @NotNull String name, @NotNull String email, @NotNull String phone,
        @NotNull String content, @NotNull Instant createdAt, @NotNull String note, String handledBy, Instant handledAt) {
}
