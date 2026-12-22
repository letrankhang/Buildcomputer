package com.buildpc.cart.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record CartAssembly(@NotNull Long id, @NotNull List<Part> parts) {

    public record Part(@NotNull Long variantId, @NotNull String name, @NotNull Integer quantity) {
    }
}
