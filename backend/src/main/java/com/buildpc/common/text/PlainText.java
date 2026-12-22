package com.buildpc.common.text;

import java.text.Normalizer;
import java.util.Locale;

public final class PlainText {

    private PlainText() {
    }

    public static String fold(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
    }
}
