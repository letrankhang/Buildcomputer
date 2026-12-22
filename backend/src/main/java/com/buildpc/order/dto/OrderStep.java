package com.buildpc.order.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record OrderStep(@NotNull OrderStatus status, @NotNull String note, @NotNull Instant changedAt) {
}
