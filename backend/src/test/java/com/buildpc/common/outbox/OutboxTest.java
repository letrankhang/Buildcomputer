package com.buildpc.common.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import com.buildpc.IntegrationTest;
import com.buildpc.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class OutboxTest {

    record Greeting(String name) {
    }

    /** Runs whatever the current test sets as behaviour. */
    static class ProbeHandler implements OutboxHandler {
        final List<OutboxMessage> handled = new ArrayList<>();
        Consumer<OutboxMessage> behaviour = m -> { };

        @Override
        public String eventType() {
            return "probe";
        }

        @Override
        public void handle(OutboxMessage message) {
            behaviour.accept(message);
            handled.add(message);
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock();
        }

        @Bean
        ProbeHandler probeHandler() {
            return new ProbeHandler();
        }
    }

    @Autowired OutboxService outbox;
    @Autowired OutboxStore store;
    @Autowired OutboxWorker worker;
    @Autowired ProbeHandler handler;
    @Autowired MutableClock clock;
    @Autowired TransactionTemplate tx;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        jdbc.update("delete from outbox_event");
        clock.reset();
        handler.handled.clear();
        handler.behaviour = m -> { };
    }

    private void publish(String type, Object payload) {
        tx.executeWithoutResult(s -> outbox.publish(type, payload));
    }

    private Map<String, Object> onlyRow() {
        return jdbc.queryForMap("select * from outbox_event");
    }

    private Instant nextAttemptAt() {
        return jdbc.queryForObject("select next_attempt_at from outbox_event", OffsetDateTime.class).toInstant();
    }

    @Test
    void publish_without_transaction_throws() {
        assertThatThrownBy(() -> outbox.publish("probe", new Greeting("An")))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void rolled_back_transaction_leaves_no_event() {
        tx.executeWithoutResult(s -> {
            outbox.publish("probe", new Greeting("An"));
            s.setRollbackOnly();
        });
        assertThat(jdbc.queryForObject("select count(*) from outbox_event", Long.class)).isZero();
    }

    @Test
    void handled_event_becomes_done() {
        publish("probe", new Greeting("Trần"));

        assertThat(worker.runOnce()).isEqualTo(1);

        assertThat(handler.handled).singleElement().satisfies(m -> {
            assertThat(m.eventType()).isEqualTo("probe");
            assertThat(m.payloadJson()).contains("\"name\"", "Trần");
        });
        assertThat(onlyRow()).containsEntry("status", "DONE").containsEntry("attempts", 1);
        assertThat(onlyRow().get("processed_at")).isNotNull();
        assertThat(worker.runOnce()).isZero();
    }

    @Test
    void failure_schedules_retry_with_backoff() {
        publish("probe", new Greeting("An"));
        handler.behaviour = m -> {
            throw new IllegalStateException("mail server down");
        };

        worker.runOnce();

        assertThat(onlyRow()).containsEntry("status", "PENDING").containsEntry("attempts", 1);
        assertThat((String) onlyRow().get("last_error")).contains("mail server down");
        assertThat(nextAttemptAt()).isEqualTo(MutableClock.START.plusSeconds(30));
        assertThat(worker.runOnce()).isZero();

        clock.advance(Duration.ofSeconds(30));
        handler.behaviour = m -> { };
        assertThat(worker.runOnce()).isEqualTo(1);
        assertThat(onlyRow()).containsEntry("status", "DONE").containsEntry("attempts", 2);
    }

    @Test
    void tenth_failure_marks_failed() {
        publish("probe", new Greeting("An"));
        handler.behaviour = m -> {
            throw new IllegalStateException("always");
        };

        for (int i = 1; i <= 10; i++) {
            assertThat(worker.runOnce()).as("attempt %d", i).isEqualTo(1);
            clock.advance(Duration.ofHours(1));
        }

        assertThat(onlyRow()).containsEntry("status", "FAILED").containsEntry("attempts", 10);
        assertThat(worker.runOnce()).isZero();
    }

    @Test
    void missing_handler_counts_as_failure() {
        publish("nobody-listens", new Greeting("An"));
        worker.runOnce();
        assertThat(onlyRow()).containsEntry("status", "PENDING").containsEntry("attempts", 1);
        assertThat((String) onlyRow().get("last_error")).contains("nobody-listens");
    }

    @Test
    void long_error_is_truncated_to_1000() {
        publish("probe", new Greeting("An"));
        handler.behaviour = m -> {
            throw new IllegalStateException("x".repeat(5000));
        };
        worker.runOnce();
        assertThat((String) onlyRow().get("last_error")).hasSize(1000);
    }

    @Test
    void one_bad_event_does_not_block_the_next() {
        publish("probe", new Greeting("bad"));
        publish("probe", new Greeting("good"));
        handler.behaviour = m -> {
            if (m.payloadJson().contains("bad")) {
                throw new IllegalStateException("bad");
            }
        };
        assertThat(worker.runOnce()).isEqualTo(2);
        assertThat(handler.handled).hasSize(1);
        assertThat(jdbc.queryForList("select status from outbox_event order by id", String.class))
                .containsExactly("PENDING", "DONE");
    }

    @Test
    void one_run_takes_at_most_20_events() {
        for (int i = 0; i < 25; i++) {
            publish("probe", new Greeting("n" + i));
        }
        assertThat(worker.runOnce()).isEqualTo(20);
        assertThat(worker.runOnce()).isEqualTo(5);
    }

    @Test
    void handler_runs_outside_transaction() {
        publish("probe", new Greeting("An"));
        var active = new ArrayList<Boolean>();
        handler.behaviour = m -> active.add(TransactionSynchronizationManager.isActualTransactionActive());
        worker.runOnce();
        assertThat(active).containsExactly(false);
    }

    @Test
    void crashed_claim_is_redelivered_after_5_minutes() {
        publish("probe", new Greeting("An"));
        assertThat(store.claimNext()).isPresent(); // The worker dies here.

        clock.advance(Duration.ofSeconds(299));
        assertThat(store.claimNext()).isEmpty();
        clock.advance(Duration.ofSeconds(1));
        assertThat(store.claimNext()).get().extracting(OutboxStore.Claim::attempt).isEqualTo(2);
    }

    @Test
    void crash_on_tenth_attempt_ends_as_failed() {
        publish("probe", new Greeting("An"));
        for (int i = 1; i <= 10; i++) {
            assertThat(store.claimNext()).as("claim %d", i).isPresent();
            clock.advance(Duration.ofMinutes(5));
        }
        assertThat(store.claimNext()).isEmpty();
        assertThat(onlyRow()).containsEntry("status", "FAILED").containsEntry("attempts", 10);
    }

    @Test
    void stale_worker_cannot_overwrite_newer_claim() {
        publish("probe", new Greeting("An"));
        var stale = store.claimNext().orElseThrow();
        clock.advance(Duration.ofMinutes(5));
        var fresh = store.claimNext().orElseThrow();
        var before = onlyRow();

        store.markFailed(stale, new IllegalStateException("late"));
        store.markDone(stale);
        assertThat(onlyRow()).isEqualTo(before);

        store.markDone(fresh);
        assertThat(onlyRow()).containsEntry("status", "DONE");
    }

    @Test
    void two_workers_never_claim_the_same_event() throws Exception {
        tx.executeWithoutResult(s -> {
            for (int i = 0; i < 200; i++) {
                outbox.publish("probe", new Greeting("n" + i));
            }
        });
        var start = new CountDownLatch(1);
        Callable<List<Long>> drain = () -> {
            start.await();
            var ids = new ArrayList<Long>();
            for (var claim = store.claimNext(); claim.isPresent(); claim = store.claimNext()) {
                ids.add(claim.get().message().id());
            }
            return ids;
        };
        var all = new ArrayList<Long>();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(drain);
            var b = pool.submit(drain);
            start.countDown();
            assertThat(a.get()).isNotEmpty();
            assertThat(b.get()).isNotEmpty();
            all.addAll(a.get());
            all.addAll(b.get());
        }
        assertThat(all).hasSize(200).doesNotHaveDuplicates();
    }
}
