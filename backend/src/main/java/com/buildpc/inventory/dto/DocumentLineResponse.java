package com.buildpc.inventory.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record DocumentLineResponse(@NotNull Long variantId, @NotNull String sku, @NotNull String name,
        @NotNull Integer warrantyMonths, @NotNull Integer quantity, Integer expected, Long unitCost,
        @NotNull List<String> serials) {
}
