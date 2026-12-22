package com.buildpc.content.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record ArticleSummary(@NotNull String title, @NotNull String slug, @NotNull String summary, String coverUrl,
        @NotNull Instant publishedAt) {
}
