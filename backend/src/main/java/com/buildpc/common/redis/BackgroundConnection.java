package com.buildpc.common.redis;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import org.springframework.data.redis.RedisConnectionFailureException;

/**
 * Opens the first connection without holding requests: looking up an unknown host alone can take seconds.
 * After that, Lettuce reconnects by itself and fails fast while disconnected.
 */
public class BackgroundConnection<T> {

    private static final Duration MAX_WAIT = Duration.ofMillis(500);
    private static final Duration RETRY_AFTER = Duration.ofSeconds(5);

    private final Supplier<T> connect;
    private CompletableFuture<T> attempt;
    private long startedAt;

    /** {@code connect} may block. It must throw when Redis cannot be reached. */
    public BackgroundConnection(Supplier<T> connect) {
        this.connect = connect;
    }

    /** Waits only during the first moments of an attempt; otherwise answers or fails at once. */
    public T get() {
        CompletableFuture<T> current;
        long waitNanos;
        synchronized (this) {
            var age = System.nanoTime() - startedAt;
            if (attempt == null || attempt.isCompletedExceptionally() && age > RETRY_AFTER.toNanos()) {
                attempt = CompletableFuture.supplyAsync(connect, task -> Thread.ofVirtual().start(task));
                startedAt = System.nanoTime();
                age = 0;
            }
            current = attempt;
            waitNanos = Math.max(0, MAX_WAIT.toNanos() - age);
        }
        try {
            return current.get(waitNanos, TimeUnit.NANOSECONDS);
        } catch (ExecutionException e) {
            throw new RedisConnectionFailureException("Cannot connect to Redis", e.getCause());
        } catch (TimeoutException e) {
            throw new RedisConnectionFailureException("Still connecting to Redis", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RedisConnectionFailureException("Interrupted while connecting to Redis", e);
        }
    }
}
