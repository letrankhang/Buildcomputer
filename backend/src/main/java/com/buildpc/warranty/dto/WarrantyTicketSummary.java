package com.buildpc.warranty.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record WarrantyTicketSummary(@NotNull Long id, @NotNull String code, @NotNull TicketKind kind,
        @NotNull WarrantyStatus status, @NotNull String orderCode, @NotNull String name, String serial,
        @NotNull Instant createdAt) {
}
