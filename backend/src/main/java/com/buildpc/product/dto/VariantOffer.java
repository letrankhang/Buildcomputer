package com.buildpc.product.dto;

public record VariantOffer(long variantId, long productId, long categoryId, String sku, String name, String slug, String imageUrl,
        long regularPrice, long listPrice, FlashPrice flash, int warrantyMonths, boolean onSale) {

    public VariantOffer {
        flash = flash != null && flash.price() < regularPrice ? flash : null;
    }

    public long price() {
        return priceFor(1);
    }

    public long priceFor(int quantity) {
        return usesFlash(quantity) ? flash.price() : regularPrice;
    }

    public boolean usesFlash(int quantity) {
        return flash != null && quantity <= flash.left();
    }
}
