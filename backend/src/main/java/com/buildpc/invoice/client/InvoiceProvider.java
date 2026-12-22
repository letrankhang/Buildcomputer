package com.buildpc.invoice.client;

import java.util.Optional;
import java.util.UUID;

public interface InvoiceProvider {

    // Why: an answer can get lost after the invoice was made, so the key is looked up before issuing again.
    Optional<IssuedInvoice> find(UUID key);

    IssuedInvoice issue(InvoiceData invoice);

    byte[] pdf(String number);
}
