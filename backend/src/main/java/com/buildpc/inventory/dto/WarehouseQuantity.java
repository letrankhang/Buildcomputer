package com.buildpc.inventory.dto;

import jakarta.validation.constraints.NotNull;

public record WarehouseQuantity(@NotNull Long warehouseId, @NotNull String warehouse, @NotNull Integer quantity) {
}
