package com.buildpc.order.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

public record RevenuePoint(@NotNull LocalDate from, @NotNull Long orders, @NotNull Long revenue) {
}
