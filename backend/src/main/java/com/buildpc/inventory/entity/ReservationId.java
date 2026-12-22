package com.buildpc.inventory.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public record ReservationId(String reference, Long warehouseId, Long variantId) {
}
