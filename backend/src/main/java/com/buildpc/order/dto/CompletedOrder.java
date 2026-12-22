package com.buildpc.order.dto;

import java.time.Instant;

public record CompletedOrder(String code, Instant completedAt, long items, long goods, long discount, long shippingFee,
        long assemblyFee, long total, long refunded, PaymentMethod paymentMethod) {
}
