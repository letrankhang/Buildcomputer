package com.buildpc.identity.dto;

import jakarta.validation.constraints.NotNull;

public record SessionResponse(@NotNull String accessToken) {

    @Override
    public String toString() {
        return "SessionResponse[]";
    }
}
