package com.buildpc.product.dto;

import jakarta.validation.constraints.NotNull;

public record ImageResponse(@NotNull Long id, @NotNull String url, @NotNull String smallUrl) {
}
