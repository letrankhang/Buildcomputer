package com.buildpc.common.outbox;

import java.time.Clock;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxEventRepository repository;
    private final JsonMapper json;
    private final Clock clock;

    /** Stores the event in the caller's transaction: it is sent only if that transaction commits. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String eventType, Object payload) {
        repository.save(new OutboxEvent(eventType, json.writeValueAsString(payload), clock.instant()));
    }
}
