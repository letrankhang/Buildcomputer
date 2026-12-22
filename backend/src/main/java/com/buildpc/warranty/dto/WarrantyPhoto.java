package com.buildpc.warranty.dto;

import jakarta.validation.constraints.NotNull;

public record WarrantyPhoto(@NotNull String url, @NotNull String thumbnailUrl) {
}
