package com.buildpc.setting.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ShopInfo(@NotNull String name, @NotNull String hotline, @NotNull String email,
        @NotNull String address,
        @Schema(description = "For each computer, only while the shop assembles them") Long assemblyFee) {
}
