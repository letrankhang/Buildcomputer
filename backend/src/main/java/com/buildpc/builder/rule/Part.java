package com.buildpc.builder.rule;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;

public record Part(long variantId, String name, int quantity, int available, boolean onSale,
        Map<String, Object> specs) {

    boolean has(String spec) {
        return specs.get(spec) != null;
    }

    boolean is(String spec) {
        return Boolean.TRUE.equals(specs.get(spec));
    }

    String text(String spec) {
        return String.valueOf(specs.get(spec));
    }

    double number(String spec) {
        return ((Number) specs.get(spec)).doubleValue();
    }

    String shown(String spec) {
        return BigDecimal.valueOf(number(spec)).stripTrailingZeros().toPlainString().replace('.', ',');
    }

    boolean lists(String spec, String value) {
        return ((Collection<?>) specs.get(spec)).contains(value);
    }

    // Why: 0 for a part whose capacity nobody entered, so it never meets a wish.
    public double totalGigabytes() {
        return has("capacity_gb") ? number("capacity_gb") * quantity : 0;
    }

    public boolean isHardDisk() {
        return "HDD".equals(specs.get("kind"));
    }

    Part times(int quantity) {
        return new Part(variantId, name, quantity, available, onSale, specs);
    }
}
