package com.buildpc.content.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record AdminArticle(@NotNull Long id, @NotNull String title, @NotNull String slug, @NotNull String summary,
        @NotNull String content, String coverUrl, @NotNull Boolean published, Instant publishedAt,
        @NotNull Instant updatedAt) {
}
