package com.buildpc.builder.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BuildItem(@NotNull Slot slot, @NotNull Long variantId, @NotNull @Min(1) @Max(8) Integer quantity) {

    public static BuildItem parse(String text) {
        var parts = text.split(":");
        return new BuildItem(Slot.valueOf(parts[0]), Long.valueOf(parts[1]), Integer.valueOf(parts[2]));
    }
}
