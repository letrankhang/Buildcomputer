package com.buildpc.identity.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record AccountSummary(@NotNull Long id, @NotNull String email, @NotNull String fullName,
        @NotNull String roleName, @NotNull Boolean locked, @NotNull Instant createdAt) {
}
