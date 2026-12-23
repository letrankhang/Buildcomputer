package com.buildpc.builder.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RecommendRequest(@NotNull Purpose purpose, @NotNull @Min(1) @Max(1_000_000_000) Long budget,
        @NotNull @Min(1) @Max(256) Integer ramGb, @NotNull @Min(1) @Max(16_000) Integer storageGb) {
}
