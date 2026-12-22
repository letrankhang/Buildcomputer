package com.buildpc.product.dto;

import jakarta.validation.constraints.NotNull;

public record VariantInfo(@NotNull Long id, @NotNull String sku, @NotNull String name, @NotNull Integer warrantyMonths,
        @NotNull Boolean comingSoon) {
}
