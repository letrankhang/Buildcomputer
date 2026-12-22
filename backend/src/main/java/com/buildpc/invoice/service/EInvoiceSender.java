package com.buildpc.invoice.service;

import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class EInvoiceSender implements OutboxHandler {

    private final EInvoiceService invoices;
    private final JsonMapper json;

    @Override
    public String eventType() {
        return EInvoiceService.REQUESTED;
    }

    @Override
    public void handle(OutboxMessage message) {
        invoices.issue(json.readValue(message.payloadJson(), EInvoiceService.InvoiceEvent.class).id());
    }
}
