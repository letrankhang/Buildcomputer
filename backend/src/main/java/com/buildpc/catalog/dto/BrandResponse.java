package com.buildpc.catalog.dto;

import jakarta.validation.constraints.NotNull;

public record BrandResponse(@NotNull Long id, @NotNull String name, @NotNull String slug, @NotNull Boolean active) {
}
