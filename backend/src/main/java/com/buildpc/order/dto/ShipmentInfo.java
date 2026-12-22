package com.buildpc.order.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record ShipmentInfo(@NotNull String carrier, @NotNull String trackingCode, @NotNull Instant shippedAt) {
}
