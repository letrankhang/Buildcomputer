package com.buildpc.cart.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CartLine(@NotNull Long variantId, @NotNull String sku, @NotNull String name, @NotNull String slug,
        String imageUrl, @NotNull Long price, @NotNull Long listPrice, @NotNull Integer quantity,
        CartProblem problem, @Schema(description = "Only when fewer are left than wanted") Integer available) {
}
