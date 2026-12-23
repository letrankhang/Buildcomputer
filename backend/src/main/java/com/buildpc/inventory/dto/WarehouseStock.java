package com.buildpc.inventory.dto;

import jakarta.validation.constraints.NotNull;

public record WarehouseStock(@NotNull Long warehouseId, @NotNull String warehouse, @NotNull Integer onHand,
        @NotNull Integer reserved, @NotNull Integer available) {
}
