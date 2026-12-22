package com.buildpc.builder.dto;

import jakarta.validation.constraints.NotNull;

public record PriceChange(@NotNull String name, @NotNull Long before, @NotNull Long now) {
}
