package com.buildpc.promotion.dto;

import java.util.List;
import java.util.Map;

public record Discounts(List<Discount> all, Map<Long, Long> byVariant, String couponProblem) {

    public long total() {
        return all.stream().mapToLong(Discount::amount).sum();
    }
}
