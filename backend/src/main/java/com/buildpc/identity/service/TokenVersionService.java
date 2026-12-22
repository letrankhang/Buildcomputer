package com.buildpc.identity.service;

import java.time.Duration;
import java.util.OptionalInt;

import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import com.buildpc.common.outbox.OutboxService;
import com.buildpc.common.redis.RedisAccess;
import com.buildpc.common.security.TokenVersions;
import com.buildpc.identity.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenVersionService implements TokenVersions, OutboxHandler {

    private static final String CHANGED = "identity.token-version-changed";
    // Why: no shorter than an access token, or a stale value could let a revoked token in.
    private static final Duration CACHE_TTL = Duration.ofMinutes(15);

    private final AppUserRepository users;
    private final RedisAccess redis;
    private final OutboxService outbox;
    private final JsonMapper json;

    @Override
    public OptionalInt current(long userId) {
        try {
            var cached = values().get(key(userId));
            if (cached != null) {
                return OptionalInt.of(Integer.parseInt(cached));
            }
        } catch (DataAccessException e) {
            log.warn("Redis failed, reading the token version from PostgreSQL: {}", e.getMessage());
            return load(userId);
        }
        var version = load(userId);
        version.ifPresent(value -> cache(userId, value, false));
        return version;
    }

    @Transactional
    public void revokeAccessTokens(long userId) {
        if (users.increaseTokenVersion(userId) == 0) {
            return;
        }
        var version = users.findTokenVersion(userId).orElseThrow();
        // Why: the worker repeats the Redis write, in case Redis is down right now.
        outbox.publish(CHANGED, new VersionChanged(userId));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                cache(userId, version, true);
            }
        });
    }

    @Override
    public String eventType() {
        return CHANGED;
    }

    @Override
    public void handle(OutboxMessage message) {
        var userId = json.readValue(message.payloadJson(), VersionChanged.class).userId();
        load(userId).ifPresent(version ->
                values().set(key(userId), Integer.toString(version), CACHE_TTL));
    }

    private OptionalInt load(long userId) {
        return users.findTokenVersion(userId).map(OptionalInt::of).orElseGet(OptionalInt::empty);
    }

    // Why: a reader may hold a value older than a change that just happened.
    private void cache(long userId, int version, boolean overwrite) {
        try {
            if (overwrite) {
                values().set(key(userId), Integer.toString(version), CACHE_TTL);
            } else {
                values().setIfAbsent(key(userId), Integer.toString(version), CACHE_TTL);
            }
        } catch (DataAccessException e) {
            log.warn("Redis failed, the token version is not cached: {}", e.getMessage());
        }
    }

    private ValueOperations<String, String> values() {
        return redis.get().opsForValue();
    }

    private static String key(long userId) {
        return "auth:ver:" + userId;
    }

    record VersionChanged(long userId) {
    }
}
