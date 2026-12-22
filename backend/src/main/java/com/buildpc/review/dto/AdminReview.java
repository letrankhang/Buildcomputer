package com.buildpc.review.dto;

import jakarta.validation.constraints.NotNull;

public record AdminReview(@NotNull ReviewResponse review, @NotNull ReviewStatus status, @NotNull String productName,
        @NotNull String productSlug, @NotNull String orderCode) {
}
