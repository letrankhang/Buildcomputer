package com.buildpc.product.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record ProductResponse(@NotNull Long id, @NotNull Long categoryId, @NotNull Long brandId, @NotNull String name,
        @NotNull String slug, @NotNull String description, @NotNull Integer warrantyMonths,
        @NotNull String warrantyPolicy, @NotNull Boolean active, @NotNull Integer version,
        @NotNull List<VariantResponse> variants, @NotNull List<ImageResponse> images) {
}
