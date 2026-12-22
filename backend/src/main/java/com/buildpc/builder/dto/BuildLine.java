package com.buildpc.builder.dto;

import jakarta.validation.constraints.NotNull;

public record BuildLine(@NotNull Slot slot, @NotNull Long variantId, @NotNull Integer quantity, @NotNull String name,
        @NotNull String slug, String imageUrl, @NotNull Long price, @NotNull Long listPrice,
        @NotNull Boolean inStock) {
}
