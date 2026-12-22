package com.buildpc.report.dto;

import jakarta.validation.constraints.NotNull;

public record TopCustomer(@NotNull String name, @NotNull String email, @NotNull Long orders, @NotNull Long spent) {
}
