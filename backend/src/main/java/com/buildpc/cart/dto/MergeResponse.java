package com.buildpc.cart.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record MergeResponse(@NotNull Integer added,
        @Schema(description = "Some goods were left out or reduced") @NotNull Boolean reduced) {
}
