package com.buildpc.shop.dto;

import java.util.List;

import com.buildpc.review.dto.Rating;
import jakarta.validation.constraints.NotNull;

public record ShopProduct(@NotNull Long id, @NotNull Long compareGroup, @NotNull String name, @NotNull String slug, @NotNull String description,
        @NotNull String brandName, @NotNull Integer warrantyMonths, @NotNull String warrantyPolicy,
        @NotNull List<Crumb> categories, @NotNull List<String> imageUrls, @NotNull List<ShopVariant> variants,
        @NotNull Rating rating) {
}
