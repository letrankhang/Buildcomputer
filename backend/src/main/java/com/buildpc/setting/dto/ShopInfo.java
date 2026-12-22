package com.buildpc.setting.dto;

import jakarta.validation.constraints.NotNull;

public record ShopInfo(@NotNull String name, @NotNull String hotline, @NotNull String email,
        @NotNull String address) {
}
