package com.buildpc.identity.dto;

import jakarta.validation.constraints.NotNull;

public record ProfileResponse(@NotNull String email, @NotNull String fullName, String phone) {
}
