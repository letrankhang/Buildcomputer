package com.buildpc.builder.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record BuildCheck(@NotNull Boolean purchasable, @NotNull Long total, @NotNull Integer estimatedWatt,
        @NotNull Integer recommendedPsuWatt, @NotNull List<Slot> missingSlots, @NotNull List<RuleFinding> results,
        @NotNull List<BuildLine> items) {
}
