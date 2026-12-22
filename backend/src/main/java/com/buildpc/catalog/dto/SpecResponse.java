package com.buildpc.catalog.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record SpecResponse(@NotNull Long id, @NotNull Long categoryId, @NotNull String code, @NotNull String label,
        @NotNull SpecKind type, String unit, @NotNull List<String> options, @NotNull Boolean sharedOptions,
        @NotNull Boolean required, String requiredIfCode, String requiredIfValue,
        @NotNull Boolean filterable, @NotNull Boolean builder, @NotNull Integer position) {
}
