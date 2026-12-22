package com.buildpc.review.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record ReviewResponse(@NotNull Long id, @NotNull String author, @NotNull Integer rating,
        @NotNull String content, @NotNull Instant createdAt, String reply) {
}
