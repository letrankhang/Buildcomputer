package com.buildpc.identity.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record AccessOptions(@NotNull List<RoleOption> roles, @NotNull List<PermissionOption> permissions) {

    public record RoleOption(@NotNull String code, @NotNull String name, @NotNull Boolean staff,
            @NotNull List<String> permissions) {
    }

    public record PermissionOption(@NotNull String code, @NotNull String name) {
    }
}
