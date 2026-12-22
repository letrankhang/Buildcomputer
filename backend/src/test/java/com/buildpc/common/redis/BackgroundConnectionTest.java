package com.buildpc.common.redis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;

class BackgroundConnectionTest {

    @Test
    void slow_connection_holds_only_the_first_caller_briefly() throws Exception {
        var attempts = new AtomicInteger();
        var reachable = new CountDownLatch(1);
        var connection = new BackgroundConnection<>(() -> {
            attempts.incrementAndGet();
            try {
                reachable.await();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            return "connected";
        });

        var start = System.nanoTime();
        for (int i = 0; i < 20; i++) {
            assertThatThrownBy(connection::get).isInstanceOf(RedisConnectionFailureException.class);
        }
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));

        reachable.countDown();
        Thread.sleep(200);
        assertThat(connection.get()).isEqualTo("connected");
        assertThat(attempts).hasValue(1);
    }

    @Test
    void failed_connection_is_tried_again_after_a_pause() throws Exception {
        var attempts = new AtomicInteger();
        var connection = new BackgroundConnection<>(() -> {
            if (attempts.incrementAndGet() == 1) {
                throw new IllegalStateException("down");
            }
            return "connected";
        });

        assertThatThrownBy(connection::get).hasRootCauseMessage("down");
        assertThatThrownBy(connection::get).hasRootCauseMessage("down");
        assertThat(attempts).hasValue(1);
        Thread.sleep(5_100);
        assertThat(connection.get()).isEqualTo("connected");
    }
}
