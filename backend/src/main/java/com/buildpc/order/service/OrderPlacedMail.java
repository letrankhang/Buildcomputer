package com.buildpc.order.service;

import com.buildpc.common.mail.Mailer;
import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class OrderPlacedMail implements OutboxHandler {

    private final OrderMails mails;
    private final Mailer mailer;
    private final JsonMapper json;

    @Override
    public String eventType() {
        return OrderService.PLACED;
    }

    @Override
    public void handle(OutboxMessage message) {
        var mail = mails.placed(json.readValue(message.payloadJson(), OrderService.OrderEvent.class).code());
        mailer.send(mail.recipient(), mail.subject(), mail.text());
    }
}
