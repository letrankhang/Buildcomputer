package com.buildpc.warranty.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record RefundRequest(@NotNull @Min(1) @Max(100_000_000_000L) Long amount) {
}
