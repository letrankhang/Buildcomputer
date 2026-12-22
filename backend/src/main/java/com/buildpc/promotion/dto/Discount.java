package com.buildpc.promotion.dto;

import jakarta.validation.constraints.NotNull;

public record Discount(@NotNull String name, @NotNull Long amount) {
}
