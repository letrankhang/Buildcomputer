package com.buildpc.inventory.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record GoodsLine(@NotNull Long variantId, @NotNull String sku, @NotNull String name,
        @NotNull Integer warrantyMonths, @NotNull Integer quantity, @NotNull List<String> serials,
        @NotNull List<WarehouseQuantity> warehouses) {
}
