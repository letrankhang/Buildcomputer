package com.buildpc.inventory.dto;

import jakarta.validation.constraints.NotNull;

public record SupplierResponse(@NotNull Long id, @NotNull String name, @NotNull String phone, @NotNull String email,
        @NotNull String address, @NotNull String note, @NotNull Boolean active) {
}
