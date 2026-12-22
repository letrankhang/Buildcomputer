package com.buildpc.cart.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddToCartRequest(@NotNull Long variantId, @NotNull @Min(1) @Max(99) Integer quantity) {
}
