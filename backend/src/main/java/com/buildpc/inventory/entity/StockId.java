package com.buildpc.inventory.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public record StockId(Long warehouseId, Long variantId) {
}
