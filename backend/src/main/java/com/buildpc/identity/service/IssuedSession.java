package com.buildpc.identity.service;

import java.time.Duration;

/** The only moment the plain refresh token exists on the server. */
public record IssuedSession(String accessToken, String refreshToken, Duration lifetime) {

    @Override
    public String toString() {
        return "IssuedSession[]";
    }
}
