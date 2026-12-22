package com.buildpc.identity.dto;

import java.util.Set;

import jakarta.validation.constraints.NotNull;

public record ExtraPermissionsRequest(@NotNull Set<@NotNull String> permissions) {
}
