package com.buildpc.product.dto;

public record VariantOffer(long variantId, String sku, String name, String slug, String imageUrl, long price,
        long listPrice, int warrantyMonths, boolean onSale) {
}
