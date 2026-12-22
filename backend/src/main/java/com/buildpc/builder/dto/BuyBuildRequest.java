package com.buildpc.builder.dto;

import jakarta.validation.constraints.NotNull;

public record BuyBuildRequest(@NotNull Boolean acceptWarnings, @NotNull Boolean assemble) {
}
