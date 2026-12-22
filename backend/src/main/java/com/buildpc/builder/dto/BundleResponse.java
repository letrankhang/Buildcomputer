package com.buildpc.builder.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record BundleResponse(@NotNull Long variantId, @NotNull String sku, @NotNull String name,
        @NotNull Integer available, @NotNull List<Component> components) {

    public record Component(@NotNull String sku, @NotNull String name, @NotNull Integer quantity) {
    }
}
