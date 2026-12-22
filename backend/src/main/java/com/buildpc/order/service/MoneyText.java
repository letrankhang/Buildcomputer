package com.buildpc.order.service;

import java.text.NumberFormat;
import java.util.Locale;

final class MoneyText {

    private MoneyText() {
    }

    static String of(long amount) {
        return NumberFormat.getInstance(Locale.of("vi", "VN")).format(amount) + "đ";
    }
}
