package com.buildpc.shop.dto;

import jakarta.validation.constraints.NotNull;

public record Crumb(@NotNull String name, @NotNull String slug) {
}
