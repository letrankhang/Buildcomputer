package com.buildpc.common.outbox;

// Why: delivered at least once, so handlers use the id to ignore duplicates.
public record OutboxMessage(long id, String eventType, String payloadJson) {
}
