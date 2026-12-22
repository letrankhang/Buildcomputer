package com.buildpc.promotion.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record FlashSaleResponse(@NotNull Long id, @NotNull Schedule schedule, @NotNull List<Item> items) {

    @Schema(name = "FlashSaleItem")
    public record Item(@NotNull String sku, @NotNull String name, @NotNull Long price, @NotNull Integer quantity,
            @NotNull Integer sold) {
    }
}
