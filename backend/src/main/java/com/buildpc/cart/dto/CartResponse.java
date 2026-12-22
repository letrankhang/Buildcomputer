package com.buildpc.cart.dto;

import java.util.List;

import com.buildpc.promotion.dto.Discount;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record CartResponse(@NotNull List<CartLine> lines, @NotNull Integer count, @NotNull Long subtotal,
        @NotNull List<Discount> discounts,
        @NotNull Boolean ready, @NotNull List<CartAssembly> assemblies,
        @Schema(description = "For each computer, only while the shop assembles them") Long assemblyFee) {
}
