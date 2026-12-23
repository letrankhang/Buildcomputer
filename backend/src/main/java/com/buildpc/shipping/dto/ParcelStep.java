package com.buildpc.shipping.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record ParcelStep(@NotNull ParcelStatus status, @NotNull String place, @NotNull Instant happenedAt) {
}
