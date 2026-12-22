package com.buildpc.shop.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record Comparison(@NotNull List<ProductCard> products, @NotNull List<Row> rows) {

    @Schema(name = "ComparisonRow")
    public record Row(@NotNull String label, @Schema(description = "One for each product, empty when unknown")
            @NotNull List<String> values, @NotNull Boolean differs) {
    }
}
