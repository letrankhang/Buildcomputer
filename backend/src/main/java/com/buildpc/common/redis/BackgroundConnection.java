package com.buildpc.common.redis;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

import org.springframework.data.redis.RedisConnectionFailureException;

// Why: looking up an unknown host can block for seconds, so requests must not wait for it.
public class BackgroundConnection<T> {

    private static final Duration MAX_WAIT = Duration.ofMillis(500);
    private static final Duration RETRY_AFTER = Duration.ofSeconds(5);

    private final Supplier<T> connect;
    private CompletableFuture<T> attempt;
    private long startedAt;

    public BackgroundConnection(Supplier<T> connect) {
        this.connect = connect;
    }

    public synchronized void start() {
        if (attempt == null) {
            connect();
        }
    }

    public synchronized void startAgain() {
        connect();
    }

    private void connect() {
        attempt = CompletableFuture.supplyAsync(connect, task -> Thread.ofVirtual().start(task));
        startedAt = System.nanoTime();
    }

    public T get() {
        CompletableFuture<T> current;
        long waitNanos;
        synchronized (this) {
            var age = System.nanoTime() - startedAt;
            if (attempt == null || attempt.isCompletedExceptionally() && age > RETRY_AFTER.toNanos()) {
                connect();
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
