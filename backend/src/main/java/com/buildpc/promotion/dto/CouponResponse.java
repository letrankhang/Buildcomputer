package com.buildpc.promotion.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record CouponResponse(@NotNull Long id, @NotNull Schedule schedule, @NotNull String code, Integer percent,
        Long amount, Long maxDiscount, @NotNull Long minOrder, @NotNull CouponScope scope,
        @NotNull List<String> targets, Integer totalUses, Integer usesPerCustomer, @NotNull Integer used) {
}
