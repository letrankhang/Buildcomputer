package com.buildpc.order.dto;

import java.util.Map;
import java.util.Set;

public enum OrderStatus {
    PENDING, PROCESSING, SHIPPING, DELIVERY_FAILED, COMPLETED, CANCELLED;

    private static final Map<OrderStatus, Set<OrderStatus>> NEXT = Map.of(
            PENDING, Set.of(PROCESSING, CANCELLED),
            PROCESSING, Set.of(SHIPPING, CANCELLED),
            SHIPPING, Set.of(COMPLETED, DELIVERY_FAILED),
            DELIVERY_FAILED, Set.of(SHIPPING, CANCELLED),
            COMPLETED, Set.of(),
            CANCELLED, Set.of());

    public boolean canMoveTo(OrderStatus next) {
        return NEXT.get(this).contains(next);
    }
}
