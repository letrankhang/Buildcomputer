package com.buildpc.builder.dto;

import jakarta.validation.constraints.NotNull;

public record BuildTemplate(@NotNull Long id, @NotNull String name, @NotNull Purpose purpose, @NotNull Boolean active,
        @NotNull BuildCheck check) {
}
