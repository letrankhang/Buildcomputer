package com.buildpc.product.dto;

import java.util.List;
import java.util.Map;

public record ShelfItem(long id, long categoryId, String name, String slug, long price, long listPrice, String imageUrl,
        List<Long> variantIds, Map<String, Object> specs) {
}
