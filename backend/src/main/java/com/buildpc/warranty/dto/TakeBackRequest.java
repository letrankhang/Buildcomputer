package com.buildpc.warranty.dto;

import jakarta.validation.constraints.NotNull;

public record TakeBackRequest(@NotNull Boolean resellable) {
}
