package com.buildpc.identity.dto;

import jakarta.validation.constraints.NotNull;

public record SessionResponse(@NotNull String accessToken) {

    /** Keeps the token out of logs. */
    @Override
    public String toString() {
        return "SessionResponse[]";
    }
}
