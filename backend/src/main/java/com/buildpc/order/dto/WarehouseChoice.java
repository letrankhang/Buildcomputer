package com.buildpc.order.dto;

import jakarta.validation.constraints.NotNull;

public record WarehouseChoice(@NotNull Long warehouseId) {
}
