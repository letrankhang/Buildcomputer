package com.buildpc.builder.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Slot {
    CPU("CPU", true, false),
    MAINBOARD("Mainboard", true, false),
    RAM("RAM", true, true),
    GPU("Card đồ họa", false, false),
    STORAGE("Ổ cứng", true, true),
    PSU("Nguồn", true, false),
    CASE("Vỏ máy", true, false),
    COOLER("Tản nhiệt", false, false);

    private final String label;
    private final boolean alwaysRequired;
    private final boolean repeatable;
}
