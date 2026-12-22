package com.buildpc.warranty.dto;

public enum TicketKind {
    WARRANTY("BH"), RETURN("DT");

    private final String prefix;

    TicketKind(String prefix) {
        this.prefix = prefix;
    }

    public String code(long id) {
        return prefix + "%06d".formatted(id);
    }
}
