package com.buildpc.order.dto;

import java.net.URI;

import jakarta.validation.constraints.NotNull;

public record PaymentSession(@NotNull URI url) {
}
