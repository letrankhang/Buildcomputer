package com.buildpc.shop.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public record ShopVariant(@NotNull Long id, @NotNull String sku, @NotNull String name, @NotNull Long price,
        @NotNull Long listPrice, Instant saleUntil, @NotNull Availability availability,
        @NotNull List<SpecValue> specs) {

    public record SpecValue(@NotNull String label, @NotNull String value) {
    }
}
