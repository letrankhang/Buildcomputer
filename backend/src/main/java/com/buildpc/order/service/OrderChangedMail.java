package com.buildpc.order.service;

import com.buildpc.common.mail.Mailer;
import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class OrderChangedMail implements OutboxHandler {

    private final OrderMails mails;
    private final Mailer mailer;
    private final JsonMapper json;

    @Override
    public String eventType() {
        return OrderWorkflow.CHANGED;
    }

    @Override
    public void handle(OutboxMessage message) {
        var event = json.readValue(message.payloadJson(), OrderWorkflow.OrderChanged.class);
        var mail = mails.changed(event.code(), event.status());
        mailer.send(mail.recipient(), mail.subject(), mail.text());
    }
}
