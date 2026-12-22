package com.buildpc.identity.service;

import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import com.buildpc.identity.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class StaffInvitation implements OutboxHandler {

    static final String EVENT = "identity.staff-invited";

    private final AppUserRepository users;
    private final AccountMailer mailer;
    private final JsonMapper json;

    record Invited(long userId) {
    }

    @Override
    public String eventType() {
        return EVENT;
    }

    @Override
    public void handle(OutboxMessage message) {
        var userId = json.readValue(message.payloadJson(), Invited.class).userId();
        users.findById(userId).filter(user -> !user.isLocked()).ifPresent(user -> {
            try {
                mailer.sendInvitation(user.getEmail());
            } catch (MailException e) {
                // Why: the outbox logs the error, and the original message can contain the address.
                throw new IllegalStateException("Sending an invitation failed: " + e.getClass().getName());
            }
        });
    }
}
