package com.buildpc.order.dto;

import jakarta.validation.constraints.NotNull;

public record OrderLine(@NotNull Long variantId, @NotNull String sku, @NotNull String name,
        @NotNull Long unitPrice, @NotNull Integer quantity, @NotNull Long discount,
        @NotNull Integer warrantyMonths) {
}
