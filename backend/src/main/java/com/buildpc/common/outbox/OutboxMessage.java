package com.buildpc.common.outbox;

/** Delivered at least once: handlers use {@code id} to ignore duplicates. */
public record OutboxMessage(long id, String eventType, String payloadJson) {
}
