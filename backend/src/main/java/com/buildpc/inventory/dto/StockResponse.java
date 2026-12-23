package com.buildpc.inventory.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record StockResponse(@NotNull Long variantId, @NotNull String sku, @NotNull String name,
        @NotNull Integer warrantyMonths, @NotNull Integer onHand, @NotNull Integer reserved,
        @NotNull Integer available, @NotNull Integer lowThreshold, @NotNull Boolean low,
        @NotNull Boolean assembledFromParts, @NotNull List<WarehouseStock> warehouses) {
}
