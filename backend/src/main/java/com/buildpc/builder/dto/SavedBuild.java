package com.buildpc.builder.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotNull;

public record SavedBuild(@NotNull Long id, @NotNull String name, String shareCode, @NotNull Instant updatedAt,
        @NotNull BuildCheck check, @NotNull List<PriceChange> priceChanges) {
}
