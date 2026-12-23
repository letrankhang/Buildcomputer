package com.buildpc.builder.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record BuildPlans(@NotNull List<BuildPlan> plans, Long lowestTotal) {
}
