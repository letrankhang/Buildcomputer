package com.buildpc.common.security;

import com.buildpc.common.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** CSRF protection for endpoints that authenticate with a cookie. */
@Component
@RequiredArgsConstructor
public class WebOriginGuard {

    private final SecurityProperties properties;

    public void check(String origin) {
        if (origin == null || !properties.webOrigins().contains(origin)) {
            throw new ForeignOriginException();
        }
    }

    private static class ForeignOriginException extends ApiException {
        ForeignOriginException() {
            super(HttpStatus.FORBIDDEN, "ORIGIN_NOT_ALLOWED", "Yêu cầu bị từ chối",
                    "Yêu cầu không được gửi từ website của cửa hàng");
        }
    }
}
