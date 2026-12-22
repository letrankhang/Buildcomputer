package com.buildpc.order.dto;

import jakarta.validation.constraints.NotNull;

public record SalesTotals(@NotNull Long orders, @NotNull Long goods, @NotNull Long discounts, @NotNull Long refunds,
        @NotNull Long shippingFees, @NotNull Long assemblyFees) {
}
