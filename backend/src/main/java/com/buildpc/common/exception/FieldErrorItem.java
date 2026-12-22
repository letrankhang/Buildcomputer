package com.buildpc.common.exception;

import jakarta.validation.constraints.NotNull;

public record FieldErrorItem(@NotNull String field, @NotNull String message) {
}
