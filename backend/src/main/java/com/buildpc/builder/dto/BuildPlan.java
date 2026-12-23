package com.buildpc.builder.dto;

import jakarta.validation.constraints.NotNull;

public record BuildPlan(@NotNull PlanStyle style, @NotNull Slot focus, @NotNull BuildCheck check) {
}
