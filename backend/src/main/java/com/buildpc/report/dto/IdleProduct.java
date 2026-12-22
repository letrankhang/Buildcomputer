package com.buildpc.report.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record IdleProduct(@NotNull String sku, @NotNull String name, @NotNull Integer quantity, @NotNull Instant lastMoved) {
}
