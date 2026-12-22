package com.buildpc.common.outbox;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Each method is one short transaction, so nothing is locked while a handler runs. */
@Slf4j
@Component
@RequiredArgsConstructor
class OutboxStore {

    static final int MAX_ATTEMPTS = 10;
    static final Duration LEASE = Duration.ofMinutes(5);

    private static final Duration FIRST_BACKOFF = Duration.ofSeconds(30);
    private static final Duration MAX_BACKOFF = Duration.ofHours(1);
    private static final int MAX_ERROR_LENGTH = 1000;

    record Claim(OutboxMessage message, int attempt) {
    }

    private final OutboxEventRepository repository;
    private final Clock clock;

    @Transactional
    Optional<Claim> claimNext() {
        var now = clock.instant();
        while (true) {
            var due = repository.lockNextDue(now);
            if (due.isEmpty()) {
                return Optional.empty();
            }
            var event = due.get();
            if (event.getAttempts() >= MAX_ATTEMPTS) { // The last attempt never reported back.
                event.giveUp();
                repository.saveAndFlush(event);
                log.error("Outbox event {} ({}) failed: no result after {} attempts",
                        event.getId(), event.getEventType(), MAX_ATTEMPTS);
                continue;
            }
            event.claimUntil(now.plus(LEASE));
            var message = new OutboxMessage(event.getId(), event.getEventType(), event.getPayload());
            return Optional.of(new Claim(message, event.getAttempts()));
        }
    }

    @Transactional
    void markDone(Claim claim) {
        warnIfStale(claim, repository.markDone(claim.message().id(), claim.attempt(), clock.instant()));
    }

    @Transactional
    void markFailed(Claim claim, Exception error) {
        var message = claim.message();
        var last = claim.attempt() >= MAX_ATTEMPTS;
        var updated = repository.markFailed(message.id(), claim.attempt(),
                last ? OutboxStatus.FAILED : OutboxStatus.PENDING,
                clock.instant().plus(backoff(claim.attempt())), describe(error));
        warnIfStale(claim, updated);
        if (updated == 0) {
            return;
        }
        if (last) {
            log.error("Outbox event {} ({}) failed after {} attempts", message.id(), message.eventType(),
                    MAX_ATTEMPTS, error);
        } else {
            log.warn("Outbox event {} ({}) failed on attempt {}, will retry: {}", message.id(), message.eventType(),
                    claim.attempt(), error.toString());
        }
    }

    static Duration backoff(int attempt) {
        var delay = FIRST_BACKOFF.multipliedBy(1L << Math.min(attempt - 1, 20));
        return delay.compareTo(MAX_BACKOFF) > 0 ? MAX_BACKOFF : delay;
    }

    private static String describe(Exception error) {
        var text = error.toString().replace("\u0000", ""); // PostgreSQL rejects NUL in text.
        return text.length() > MAX_ERROR_LENGTH ? text.substring(0, MAX_ERROR_LENGTH) : text;
    }

    private static void warnIfStale(Claim claim, int updatedRows) {
        if (updatedRows == 0) {
            log.warn("Outbox event {} was claimed again before attempt {} finished; result ignored",
                    claim.message().id(), claim.attempt());
        }
    }
}
