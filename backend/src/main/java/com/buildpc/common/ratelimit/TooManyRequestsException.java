package com.buildpc.common.ratelimit;

import java.time.Duration;

import com.buildpc.common.exception.ApiException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

public class TooManyRequestsException extends ApiException {

    private final long seconds;

    public TooManyRequestsException(Duration wait) {
        super(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_REQUESTS", "Thử lại quá nhiều lần",
                "Bạn đã thử quá nhiều lần. Vui lòng thử lại sau " + Math.max(1, wait.plusSeconds(59).toMinutes())
                        + " phút");
        this.seconds = Math.max(1, wait.plusMillis(999).toSeconds());
    }

    @Override
    public HttpHeaders headers() {
        var headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, Long.toString(seconds));
        return headers;
    }
}
