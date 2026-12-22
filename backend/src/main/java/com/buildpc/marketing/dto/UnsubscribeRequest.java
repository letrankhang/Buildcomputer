package com.buildpc.marketing.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record UnsubscribeRequest(@NotNull UUID token) {
}
