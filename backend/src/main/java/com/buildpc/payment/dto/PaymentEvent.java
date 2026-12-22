package com.buildpc.payment.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record PaymentEvent(@NotNull String provider, @NotNull String transactionId, @NotNull Long amount,
        @NotNull PaymentOutcome outcome, @NotNull Instant receivedAt) {
}
