package com.buildpc.shop.dto;

import jakarta.validation.constraints.NotNull;

public record VariantAvailability(@NotNull Long variantId, @NotNull Availability availability) {
}
