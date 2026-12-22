package com.buildpc.warranty.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record RepairLog(@NotNull String note, @NotNull String createdBy, @NotNull Instant createdAt) {
}
