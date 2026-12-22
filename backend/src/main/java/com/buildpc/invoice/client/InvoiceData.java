package com.buildpc.invoice.client;

import java.util.List;
import java.util.UUID;

public record InvoiceData(UUID key, String orderCode, Buyer buyer, List<Line> lines, long total,
        String adjustedNumber) {

    public record Buyer(String name, String taxCode, String address, String email) {
    }

    public record Line(String name, int quantity, long amount) {
    }
}
