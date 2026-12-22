package com.buildpc.common.exception;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

/** Base of every error a module raises on purpose. The message is shown to users as {@code detail}. */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final String title;

    protected ApiException(HttpStatus status, String code, String title, String detail) {
        super(detail);
        this.status = status;
        this.code = code;
        this.title = title;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public String title() {
        return title;
    }

    /** Extra response headers. */
    public HttpHeaders headers() {
        return HttpHeaders.EMPTY;
    }
}
