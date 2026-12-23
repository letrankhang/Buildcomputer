package com.buildpc.shipping.dto;

import jakarta.validation.constraints.NotNull;

public record CarrierInfo(@NotNull String code, @NotNull String name) {
}
