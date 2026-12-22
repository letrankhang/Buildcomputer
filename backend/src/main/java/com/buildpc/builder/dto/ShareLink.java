package com.buildpc.builder.dto;

import jakarta.validation.constraints.NotNull;

public record ShareLink(@NotNull String code) {
}
