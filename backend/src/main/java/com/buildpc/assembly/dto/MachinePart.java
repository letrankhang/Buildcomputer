package com.buildpc.assembly.dto;

import jakarta.validation.constraints.NotNull;

public record MachinePart(@NotNull String sku, @NotNull String name, @NotNull Integer quantity) {
}
