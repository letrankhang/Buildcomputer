package com.buildpc.review.dto;

import jakarta.validation.constraints.NotNull;

public record ReviewableItem(@NotNull Long itemId, @NotNull String name, String imageUrl) {
}
