package com.buildpc.common.exception;

import java.util.List;

/** Body of every API error (RFC 9457). Clients branch on {@code code}, never on the text. */
public record ProblemResponse(
        String title,
        int status,
        String code,
        String detail,
        List<FieldErrorItem> errors,
        String requestId) {
}
