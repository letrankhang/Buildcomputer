package com.buildpc.warranty.service;

import com.buildpc.common.mail.Mailer;
import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class WarrantyChangedMail implements OutboxHandler {

    private final WarrantyMails mails;
    private final Mailer mailer;
    private final JsonMapper json;

    @Override
    public String eventType() {
        return WarrantyService.CHANGED;
    }

    @Override
    public void handle(OutboxMessage message) {
        var event = json.readValue(message.payloadJson(), WarrantyService.TicketChanged.class);
        var mail = mails.changed(event.id(), event.status());
        mailer.send(mail.recipient(), mail.subject(), mail.text());
    }
}
