package com.buildpc.inventory.dto;

import jakarta.validation.constraints.NotNull;

public record WarehouseResponse(@NotNull Long id, @NotNull String name, @NotNull String address) {
}
