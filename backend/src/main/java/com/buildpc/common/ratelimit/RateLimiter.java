package com.buildpc.common.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.util.function.Function;

import com.buildpc.common.redis.BackgroundConnection;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.TimeMeter;
import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.lettuce.core.RedisClient;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.RedisCodec;
import io.lettuce.core.codec.StringCodec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.ContextRestartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.stereotype.Component;

// Why: when Redis is down nothing is limited, so that people can still log in.
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimiter {

    private static final Duration REDIS_TIMEOUT = Duration.ofMillis(500);

    private final LettuceConnectionFactory redis;
    private final Clock clock;
    private final BackgroundConnection<ProxyManager<String>> buckets = new BackgroundConnection<>(this::connect);

    // Why: the first connection of a fresh JVM is too slow for the first customer to wait for.
    @EventListener(ApplicationStartedEvent.class)
    void connectEarly() {
        buckets.start();
    }

    // Why: Spring closes the Redis client on a pause, and the old connection stays closed for good.
    @EventListener(ContextRestartedEvent.class)
    void connectAgain() {
        buckets.startAgain();
    }

    public void take(String key, Limit limit) {
        var probe = onBucket(key, limit, bucket -> bucket.tryConsumeAndReturnRemaining(1));
        if (probe != null && !probe.isConsumed()) {
            throw new TooManyRequestsException(Duration.ofNanos(probe.getNanosToWaitForRefill()));
        }
    }

    public void giveBack(String key, Limit limit) {
        onBucket(key, limit, bucket -> {
            bucket.addTokens(1);
            return true;
        });
    }

    public void clear(String key) {
        withRedis(buckets -> {
            buckets.removeProxy("rate:" + key);
            return true;
        });
    }

    private <T> T onBucket(String key, Limit limit, Function<Bucket, T> action) {
        return withRedis(buckets -> action.apply(buckets.getProxy("rate:" + key, () -> configuration(limit))));
    }

    private <T> T withRedis(Function<ProxyManager<String>, T> action) {
        try {
            return action.apply(buckets.get());
        } catch (RuntimeException e) {
            log.error("Rate limiting is off because Redis failed", e);
            return null;
        }
    }

    private static BucketConfiguration configuration(Limit limit) {
        return BucketConfiguration.builder()
                .addLimit(band -> band.capacity(limit.attempts()).refillIntervally(limit.attempts(), limit.window()))
                .build();
    }

    private ProxyManager<String> connect() {
        var connection = ((RedisClient) redis.getRequiredNativeClient())
                .connect(RedisCodec.of(StringCodec.UTF8, ByteArrayCodec.INSTANCE));
        return Bucket4jLettuce.casBasedBuilder(connection)
                .clientClock(timeMeter())
                .requestTimeout(REDIS_TIMEOUT)
                .expirationAfterWrite(ExpirationAfterWriteStrategy
                        .basedOnTimeForRefillingBucketUpToMax(Duration.ofMinutes(1)))
                .build();
    }

    private TimeMeter timeMeter() {
        return new TimeMeter() {
            @Override
            public long currentTimeNanos() {
                return clock.millis() * 1_000_000;
            }

            @Override
            public boolean isWallClockBased() {
                return true;
            }
        };
    }

    public record Limit(int attempts, Duration window) {
    }
}
