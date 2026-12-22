package com.buildpc.invoice.service;

import com.buildpc.common.mail.Mailer;
import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class EInvoiceMail implements OutboxHandler {

    private final EInvoiceContent content;
    private final Mailer mailer;
    private final JsonMapper json;

    @Override
    public String eventType() {
        return EInvoiceService.ISSUED;
    }

    @Override
    public void handle(OutboxMessage message) {
        var mail = content.mail(json.readValue(message.payloadJson(), EInvoiceService.InvoiceEvent.class).id());
        mailer.send(mail.recipient(), mail.subject(), mail.text());
    }
}
