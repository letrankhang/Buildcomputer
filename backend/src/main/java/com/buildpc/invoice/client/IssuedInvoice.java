package com.buildpc.invoice.client;

import java.time.Instant;

public record IssuedInvoice(String number, Instant issuedAt) {
}
