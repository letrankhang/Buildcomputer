package com.buildpc.catalog.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record CategoryNode(@NotNull Long id, @NotNull String name, @NotNull String slug,
        @NotNull List<CategoryNode> children) {
}
