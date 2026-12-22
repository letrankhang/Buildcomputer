package com.buildpc.order.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record TransferInfo(@NotNull String bank, @NotNull String account, @NotNull String owner,
        @NotNull String content, @NotNull Long amount, @NotNull Instant deadline) {
}
