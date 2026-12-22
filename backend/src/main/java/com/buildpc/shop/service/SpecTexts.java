package com.buildpc.shop.service;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

import com.buildpc.catalog.dto.SpecResponse;

final class SpecTexts {

    private SpecTexts() {
    }

    static String show(SpecResponse spec, Object value) {
        return switch (spec.type()) {
            case NUMBER -> number(value) + (spec.unit() == null ? "" : " " + spec.unit());
            case BOOLEAN -> Boolean.parseBoolean(value.toString()) ? "Có" : "Không";
            case MULTI_CHOICE -> value instanceof Collection<?> list
                    ? list.stream().map(Object::toString).collect(Collectors.joining(", ")) : value.toString();
            case CHOICE, TEXT -> value.toString();
        };
    }

    // Why: empty when a shared link holds something that is not a value of this specification.
    static Optional<Object> read(SpecResponse spec, String text) {
        return switch (spec.type()) {
            case NUMBER -> text.matches("\\d{1,10}(?:\\.\\d{1,6})?") ? Optional.of(new BigDecimal(text)) : Optional.empty();
            case BOOLEAN -> text.matches("true|false") ? Optional.of(Boolean.valueOf(text)) : Optional.empty();
            case CHOICE -> spec.options().contains(text) ? Optional.of(text) : Optional.empty();
            case MULTI_CHOICE -> spec.options().contains(text) ? Optional.of(List.of(text)) : Optional.empty();
            case TEXT -> Optional.empty();
        };
    }

    private static String number(Object value) {
        var format = NumberFormat.getInstance(Locale.of("vi", "VN"));
        format.setGroupingUsed(false);
        format.setMaximumFractionDigits(6);
        return format.format(new BigDecimal(value.toString()));
    }
}
