package com.buildpc.identity.dto;

import jakarta.validation.constraints.NotNull;

public record LockRequest(@NotNull Boolean locked) {
}
