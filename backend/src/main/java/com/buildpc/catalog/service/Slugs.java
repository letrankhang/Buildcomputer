package com.buildpc.catalog.service;

import com.buildpc.common.text.PlainText;

public final class Slugs {

    private Slugs() {
    }

    public static String choose(String wanted, String name) {
        if (wanted != null && !wanted.isBlank()) {
            return wanted;
        }
        var slug = PlainText.fold(name)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (slug.isEmpty()) {
            throw CatalogException.invalid("SLUG_REQUIRED", "Hãy nhập đường dẫn, vì tên không có chữ cái Latinh nào");
        }
        return slug;
    }
}
