package com.buildpc.promotion.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public record CurrentPromotions(@NotNull List<FlashOffer> flashSale, @NotNull List<ComboOffer> combos) {

    public record FlashOffer(@NotNull PromotedProduct product, @NotNull Long regularPrice, @NotNull Instant until,
            @NotNull Integer left) {
    }

    public record ComboOffer(@NotNull Long id, @NotNull String name, @NotNull Long discount, @NotNull Instant until,
            @NotNull List<PromotedProduct> products) {
    }

    public record PromotedProduct(@NotNull Long variantId, @NotNull String name, @NotNull String slug,
            String imageUrl, @NotNull Long price, @NotNull Long listPrice, @NotNull Integer quantity) {
    }
}
