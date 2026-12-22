package com.buildpc.common.outbox;

// Why: runs outside any transaction; timeouts must stay well below the 5 minute claim.
public interface OutboxHandler {

    String eventType();

    void handle(OutboxMessage message);
}
