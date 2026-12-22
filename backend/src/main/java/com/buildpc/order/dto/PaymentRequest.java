package com.buildpc.order.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PaymentRequest(@NotNull @Size(max = 500) @Pattern(regexp = "\\P{Cc}*") String note) {
}
