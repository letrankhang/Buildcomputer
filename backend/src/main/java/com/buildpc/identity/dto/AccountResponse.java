package com.buildpc.identity.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public record AccountResponse(@NotNull Long id, @NotNull String email, @NotNull String fullName, String phone,
        @NotNull String role, @NotNull List<String> extraPermissions, @NotNull Boolean locked,
        @NotNull Instant createdAt) {
}
