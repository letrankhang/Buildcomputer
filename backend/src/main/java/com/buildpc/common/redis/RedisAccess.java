package com.buildpc.common.redis;

import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.connection.RedisConnectionCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class RedisAccess {

    private final BackgroundConnection<StringRedisTemplate> connection;

    RedisAccess(StringRedisTemplate template) {
        this.connection = new BackgroundConnection<>(() -> {
            template.execute(RedisConnectionCommands::ping);
            return template;
        });
    }

    // Why: the first connection of a fresh JVM is too slow for the first customer to wait for.
    @EventListener(ApplicationStartedEvent.class)
    void connectEarly() {
        connection.start();
    }

    public StringRedisTemplate get() {
        return connection.get();
    }
}
