package com.buildpc.promotion.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CouponRequest(@NotNull @Valid Schedule schedule,
        @NotNull @Pattern(regexp = "[A-Za-z0-9-]{3,32}", message = "Mã gồm 3 đến 32 chữ không dấu, số hoặc gạch ngang")
        String code,
        @Min(1) @Max(100) Integer percent, @Positive @Max(100_000_000_000L) Long amount,
        @Positive @Max(100_000_000_000L) Long maxDiscount, @NotNull @Min(0) @Max(100_000_000_000L) Long minOrder,
        @NotNull CouponScope scope,
        @Schema(description = "SKUs or category slugs, by scope") @NotNull @Size(max = 200)
        List<@NotBlank @Size(max = 120) String> targets,
        @Positive Integer totalUses, @Positive Integer usesPerCustomer) {
}
