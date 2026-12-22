package com.buildpc.order.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record OrderSummary(@NotNull String code, @NotNull OrderStatus status, @NotNull PaymentMethod paymentMethod,
        @NotNull PaymentStatus paymentStatus, @NotNull String recipient, @NotNull Long total, @NotNull String firstItem,
        @NotNull Integer itemCount, @NotNull Boolean cancelRequested, @NotNull Instant createdAt) {
}
