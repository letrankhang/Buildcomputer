package com.buildpc.catalog.service;

import java.text.Normalizer;
import java.util.Locale;

public final class Slugs {

    private Slugs() {
    }

    public static String choose(String wanted, String name) {
        if (wanted != null && !wanted.isBlank()) {
            return wanted;
        }
        var slug = Normalizer.normalize(name.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (slug.isEmpty()) {
            throw CatalogException.invalid("SLUG_REQUIRED", "Hãy nhập đường dẫn, vì tên không có chữ cái Latinh nào");
        }
        return slug;
    }
}
