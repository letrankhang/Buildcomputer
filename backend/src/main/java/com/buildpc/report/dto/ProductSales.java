package com.buildpc.report.dto;

import jakarta.validation.constraints.NotNull;

public record ProductSales(@NotNull String sku, @NotNull String name, @NotNull Long quantity, @NotNull Long revenue) {
}
