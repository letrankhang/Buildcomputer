package com.buildpc.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PaymentSessionRequest(@NotNull @Size(max = 32) String provider) {
}
