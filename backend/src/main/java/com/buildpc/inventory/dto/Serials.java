package com.buildpc.inventory.dto;

public final class Serials {

    public static final String PATTERN = "[A-Za-z0-9][A-Za-z0-9._/-]{0,63}";
    public static final String HINT = "Serial chỉ gồm chữ không dấu, số và các dấu . _ / -";

    private Serials() {
    }
}
