package com.buildpc.content.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record AdminBanner(@NotNull Long id, @NotNull String title, @NotNull String link, String imageUrl,
        @NotNull Integer position, @NotNull Boolean active, Instant startsAt, Instant endsAt) {
}
