package com.buildpc.order.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record OrderLineRequest(@NotNull Long variantId, @NotNull @Min(1) @Max(99) Integer quantity) {
}
