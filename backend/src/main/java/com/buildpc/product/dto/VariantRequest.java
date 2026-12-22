package com.buildpc.product.dto;

import java.time.Instant;
import java.util.Map;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record VariantRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._-]{0,49}",
                message = "Mã SKU chỉ gồm chữ không dấu, số, dấu chấm, gạch ngang và gạch dưới") String sku,
        @NotNull @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String name, @NotNull Map<String, Object> specs,
        @NotNull @Positive @Max(100_000_000_000L) Long listPrice, @Positive Long salePrice, Instant saleFrom,
        Instant saleUntil, @NotNull @Min(0) @Max(10_000) Integer position, @NotNull Boolean active,
        Boolean comingSoon, Integer version) {
}
