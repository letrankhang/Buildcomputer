package com.buildpc.promotion.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ComboResponse(@NotNull Long id, @NotNull Schedule schedule, @NotNull Long discount,
        @NotNull List<Item> items) {

    @Schema(name = "ComboItem")
    public record Item(@NotNull String sku, @NotNull String name, @NotNull Integer quantity) {
    }
}
