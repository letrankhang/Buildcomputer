package com.buildpc.order.dto;

import jakarta.validation.constraints.NotNull;

public record OrderQueues(@NotNull Long toConfirm, @NotNull Long toShip, @NotNull Long cancelRequests,
        @NotNull Long refunds) {
}
