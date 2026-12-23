package com.buildpc.inventory.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record DocumentSummary(@NotNull Long id, @NotNull String code, @NotNull DocumentType type,
        @NotNull DocumentStatus status, @NotNull String warehouse, String toWarehouse, @NotNull String reason, @NotNull String createdBy,
        @NotNull Instant createdAt) {
}
