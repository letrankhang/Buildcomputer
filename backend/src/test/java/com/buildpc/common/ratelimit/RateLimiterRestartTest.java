package com.buildpc.common.ratelimit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ConfigurableApplicationContext;

@IntegrationTest
class RateLimiterRestartTest {

    private static final Limit ONCE = new Limit(1, Duration.ofMinutes(1));

    @Autowired RateLimiter limiter;
    @Autowired ConfigurableApplicationContext application;

    @Test
    void limits_still_hold_after_the_application_was_paused() {
        application.pause();
        application.restart();
        var key = UUID.randomUUID().toString();
        limiter.take(key, ONCE);
        assertThatThrownBy(() -> limiter.take(key, ONCE)).isInstanceOf(TooManyRequestsException.class);
    }
}
