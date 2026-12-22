package com.buildpc.invoice.dto;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record EInvoice(@NotNull Long id, @NotNull InvoiceKind kind, @NotNull String number, @NotNull Long amount,
        @NotNull Instant issuedAt) {
}
