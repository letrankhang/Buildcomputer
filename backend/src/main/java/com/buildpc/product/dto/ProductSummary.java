package com.buildpc.product.dto;

import jakarta.validation.constraints.NotNull;

public record ProductSummary(@NotNull Long id, @NotNull String name, @NotNull String categoryName,
        @NotNull String brandName, @NotNull Integer variantCount, Long lowestPrice, @NotNull Boolean active) {
}
