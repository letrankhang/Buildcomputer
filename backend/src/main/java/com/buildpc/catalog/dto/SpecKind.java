package com.buildpc.catalog.dto;

public enum SpecKind {
    NUMBER, BOOLEAN, CHOICE, MULTI_CHOICE, TEXT;

    public boolean hasOptions() {
        return this == CHOICE || this == MULTI_CHOICE;
    }
}
