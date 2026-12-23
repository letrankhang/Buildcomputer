package com.buildpc.inventory.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record MovementResponse(@NotNull Long id, @NotNull String sku, @NotNull String warehouse, @NotNull Long documentId,
        @NotNull String documentCode, @NotNull Integer quantity, @NotNull Integer before, @NotNull Integer after,
        @NotNull String createdBy, @NotNull Instant createdAt) {
}
