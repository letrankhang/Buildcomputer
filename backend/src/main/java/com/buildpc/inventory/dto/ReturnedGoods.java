package com.buildpc.inventory.dto;

import java.util.Locale;

public record ReturnedGoods(long variantId, int quantity, String serial, boolean resellable) {

    public ReturnedGoods {
        serial = serial == null ? null : serial.toUpperCase(Locale.ROOT);
    }
}
