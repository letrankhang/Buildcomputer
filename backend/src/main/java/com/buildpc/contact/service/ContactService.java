package com.buildpc.contact.service;

import java.time.Clock;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.common.web.PageResponse;
import com.buildpc.contact.dto.ContactMessage;
import com.buildpc.contact.dto.ContactRequest;
import com.buildpc.contact.repository.ContactStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ContactService {

    private final ContactStore messages;
    private final ActorDirectory accounts;
    private final Clock clock;

    @Transactional
    public void send(ContactRequest message) {
        messages.add(message, clock.instant());
    }

    @Transactional(readOnly = true)
    public PageResponse<ContactMessage> search(boolean handled, int page, int size) {
        return new PageResponse<>(messages.search(handled, page, size), page, size, messages.count(handled));
    }

    @Transactional(readOnly = true)
    public long waiting() {
        return messages.count(false);
    }

    @Transactional
    public void handle(long staff, long id, String note) {
        if (!messages.handle(id, note.strip(), accounts.email(staff), clock.instant())) {
            throw new ContactException();
        }
    }
}
