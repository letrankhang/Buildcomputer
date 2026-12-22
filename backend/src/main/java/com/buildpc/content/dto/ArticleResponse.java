package com.buildpc.content.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public record ArticleResponse(@NotNull ArticleSummary summary, @NotNull Instant updatedAt,
        @NotNull List<ArticleNode> content) {
}
