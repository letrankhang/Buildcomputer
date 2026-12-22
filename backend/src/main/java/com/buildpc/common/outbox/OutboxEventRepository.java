package com.buildpc.common.outbox;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    @Query(nativeQuery = true, value = """
            SELECT * FROM outbox_event
             WHERE status = 'PENDING' AND next_attempt_at <= :now
             ORDER BY next_attempt_at, id
             LIMIT 1
               FOR UPDATE SKIP LOCKED
            """)
    Optional<OutboxEvent> lockNextDue(Instant now);

    // The attempt number identifies the claim: a worker that lost its lease updates nothing.
    @Modifying
    @Query("""
            update OutboxEvent e set e.status = OutboxStatus.DONE, e.processedAt = :now
             where e.id = :id and e.attempts = :attempt and e.status = OutboxStatus.PENDING
            """)
    int markDone(long id, int attempt, Instant now);

    @Modifying
    @Query("""
            update OutboxEvent e set e.status = :status, e.nextAttemptAt = :nextAttemptAt, e.lastError = :error
             where e.id = :id and e.attempts = :attempt and e.status = OutboxStatus.PENDING
            """)
    int markFailed(long id, int attempt, OutboxStatus status, Instant nextAttemptAt, String error);
}
