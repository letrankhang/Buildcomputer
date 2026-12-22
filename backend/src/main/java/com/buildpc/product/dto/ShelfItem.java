package com.buildpc.product.dto;

import java.util.List;

public record ShelfItem(long id, String name, String slug, long price, long listPrice, String imageUrl,
        List<Long> variantIds) {
}
