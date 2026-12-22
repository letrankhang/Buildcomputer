package com.buildpc.common.exception;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record ProblemResponse(
        @NotNull String title,
        @NotNull int status,
        @NotNull String code,
        @NotNull String detail,
        @NotNull List<FieldErrorItem> errors,
        String requestId) {
}
