package com.buildpc.common.outbox;

/**
 * Sends one type of event to an external system. Runs outside any transaction.
 * Throwing schedules a retry. Timeouts must stay well below the 5 minute claim.
 */
public interface OutboxHandler {

    String eventType();

    void handle(OutboxMessage message);
}
