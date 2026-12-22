package com.buildpc.product.dto;

import java.time.Instant;
import java.util.Map;

import jakarta.validation.constraints.NotNull;

public record VariantResponse(@NotNull Long id, @NotNull String sku, @NotNull String name,
        @NotNull Map<String, Object> specs, @NotNull Long price, @NotNull Long listPrice, Long salePrice,
        Instant saleFrom, Instant saleUntil, @NotNull Integer position, @NotNull Boolean active,
        @NotNull Boolean comingSoon, @NotNull Integer version) {
}
