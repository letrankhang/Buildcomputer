package com.buildpc.inventory.dto;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DocumentLineRequest(@NotNull Long variantId, @NotNull @Min(0) @Max(1_000_000) Integer quantity,
        @Min(0) @Max(100_000_000_000L) Long unitCost,
        @NotNull @Size(max = 1000) List<@NotNull @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._/-]{0,63}",
                message = "Serial chỉ gồm chữ không dấu, số và các dấu . _ / -") String> serials) {
}
