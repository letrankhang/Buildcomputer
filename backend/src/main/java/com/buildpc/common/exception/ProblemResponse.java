package com.buildpc.common.exception;

import java.util.List;

import jakarta.validation.constraints.NotNull;

/** Body of every API error (RFC 9457). Clients branch on {@code code}, never on the text. */
public record ProblemResponse(
        @NotNull String title,
        @NotNull int status,
        @NotNull String code,
        @NotNull String detail,
        @NotNull List<FieldErrorItem> errors,
        String requestId) {
}
