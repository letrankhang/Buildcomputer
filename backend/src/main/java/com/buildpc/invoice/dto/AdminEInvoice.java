package com.buildpc.invoice.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record AdminEInvoice(@NotNull Long id, @NotNull String orderCode, @NotNull InvoiceKind kind,
        @NotNull InvoiceStatus status, @NotNull Long amount, String number, Instant issuedAt, @NotNull String error,
        @NotNull Instant createdAt) {
}
