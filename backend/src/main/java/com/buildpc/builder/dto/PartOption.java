package com.buildpc.builder.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record PartOption(@NotNull Long variantId, @NotNull String name, @NotNull String slug, String imageUrl,
        @NotNull Long price, @NotNull Long listPrice, @NotNull Boolean inStock, @NotNull Boolean fits,
        @NotNull List<RuleFinding> results) {
}
