package com.buildpc.assembly.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record TicketSummary(@NotNull String orderCode, @NotNull AssemblyStatus status, @NotNull Integer machines,
        String technician, @NotNull Boolean onHold, @NotNull Instant createdAt) {
}
