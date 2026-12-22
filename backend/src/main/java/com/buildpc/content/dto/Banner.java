package com.buildpc.content.dto;

import jakarta.validation.constraints.NotNull;

public record Banner(@NotNull Long id, @NotNull String title, @NotNull String link, @NotNull String imageUrl) {
}
