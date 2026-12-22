package com.buildpc.warranty.dto;

public enum WarrantyStatus {
    RECEIVED, PROCESSING, DONE, REJECTED;

    public boolean open() {
        return this == RECEIVED || this == PROCESSING;
    }
}
