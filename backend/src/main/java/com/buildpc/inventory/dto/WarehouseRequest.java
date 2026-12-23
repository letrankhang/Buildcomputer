package com.buildpc.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record WarehouseRequest(@NotBlank @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String name,
        @NotNull @Size(max = 300) @Pattern(regexp = "\\P{Cc}*") String address) {
}
