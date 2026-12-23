package com.buildpc.inventory.repository;

public record StockLevel(Long warehouseId, Long variantId, int onHand, int reserved, int lowThreshold) {

    public int available() {
        return onHand - reserved;
    }
}
