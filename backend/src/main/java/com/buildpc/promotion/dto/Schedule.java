package com.buildpc.promotion.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record Schedule(@NotBlank @Size(max = 150) @Pattern(regexp = "\\P{Cc}*") String name,
        @NotNull Instant startsAt, @NotNull Instant endsAt, @NotNull Boolean active) {
}
