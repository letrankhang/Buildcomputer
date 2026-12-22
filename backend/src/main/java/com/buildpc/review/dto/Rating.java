package com.buildpc.review.dto;

import jakarta.validation.constraints.NotNull;

public record Rating(@NotNull Double average, @NotNull Integer count) {
}
