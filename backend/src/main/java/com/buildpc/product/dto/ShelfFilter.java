package com.buildpc.product.dto;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public record ShelfFilter(Collection<Long> categoryIds, Collection<Long> brandIds, Collection<Long> productIds, String text, Long minPrice,
        Long maxPrice, Map<String, List<String>> specJson, ShelfSort sort) {
}
