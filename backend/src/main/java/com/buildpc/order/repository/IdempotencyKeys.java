package com.buildpc.order.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class IdempotencyKeys {

    public record Used(String requestHash, String orderCode) {
    }

    private final JdbcClient jdbc;

    // Why: a second request with the same key waits here until the first one is done.
    public Optional<Used> claim(long userId, UUID key, Used request, Instant now) {
        var claimed = jdbc.sql("""
                insert into idempotency_key (user_id, key, request_hash, order_code, created_at)
                values (:user, :key, :hash, :code, :now) on conflict do nothing
                """).param("user", userId).param("key", key).param("hash", request.requestHash())
                .param("code", request.orderCode()).param("now", Timestamp.from(now)).update();
        return claimed == 1 ? Optional.empty() : jdbc.sql("""
                select request_hash, order_code from idempotency_key where user_id = :user and key = :key
                """).param("user", userId).param("key", key).query(Used.class).optional();
    }
}
