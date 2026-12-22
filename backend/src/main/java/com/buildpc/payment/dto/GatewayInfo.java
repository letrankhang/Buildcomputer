package com.buildpc.payment.dto;

import jakarta.validation.constraints.NotNull;

public record GatewayInfo(@NotNull String code, @NotNull String name) {
}
