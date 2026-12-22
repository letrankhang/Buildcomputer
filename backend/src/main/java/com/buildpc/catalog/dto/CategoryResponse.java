package com.buildpc.catalog.dto;

import jakarta.validation.constraints.NotNull;

public record CategoryResponse(@NotNull Long id, Long parentId, @NotNull String name, @NotNull String slug,
        @NotNull Integer position, @NotNull Boolean active, String builderSlot) {
}
