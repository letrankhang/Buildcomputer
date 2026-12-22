package com.buildpc.audit.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public record AuditEntryResponse(@NotNull Long id, @NotNull Instant createdAt, @NotNull String actorEmail,
        @NotNull String action, @NotNull String targetType, @NotNull String targetId, @NotNull String targetLabel,
        @NotNull String ip, @NotNull List<Change> changes) {

    public record Change(@NotNull String field, String before, String after) {
    }
}
