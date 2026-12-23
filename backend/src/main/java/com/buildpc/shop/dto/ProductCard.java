package com.buildpc.shop.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record ProductCard(@NotNull Long id, @NotNull String name, @NotNull String slug, @NotNull Long price,
        @NotNull Long listPrice, String imageUrl, @NotNull Boolean severalVariants,
        @NotNull Availability availability, @NotNull List<String> highlights) {
}
