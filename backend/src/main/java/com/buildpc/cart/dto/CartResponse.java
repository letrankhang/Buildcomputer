package com.buildpc.cart.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record CartResponse(@NotNull List<CartLine> lines, @NotNull Integer count, @NotNull Long subtotal,
        @NotNull Boolean ready) {
}
