package com.buildpc.shop.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record CategoryFilters(@NotNull List<Option> brands, @NotNull List<SpecFilter> specs) {

    public record Option(@NotNull String value, @NotNull String text, @NotNull Integer count) {
    }

    public record SpecFilter(@NotNull String code, @NotNull String label, @NotNull List<Option> options) {
    }
}
