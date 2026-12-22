package com.buildpc.order.dto;

import jakarta.validation.constraints.NotNull;

public record BuyerCounts(@NotNull Long firstTime, @NotNull Long returning) {
}
