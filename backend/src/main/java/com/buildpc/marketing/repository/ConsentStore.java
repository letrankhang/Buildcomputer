package com.buildpc.marketing.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ConsentStore {

    private final JdbcClient jdbc;

    public boolean granted(long userId) {
        return jdbc.sql("select exists (select 1 from marketing_consent where user_id = :user and withdrawn_at is null)")
                .param("user", userId).query(Boolean.class).single();
    }

    public void grant(long userId, Instant now) {
        jdbc.sql("""
                insert into marketing_consent (user_id, granted_at) values (:user, :now)
                on conflict (user_id) do update set granted_at = :now, withdrawn_at = null
                 where marketing_consent.withdrawn_at is not null
                """).param("user", userId).param("now", Timestamp.from(now)).update();
    }

    public void withdraw(long userId, Instant now) {
        jdbc.sql("update marketing_consent set withdrawn_at = :now where user_id = :user and withdrawn_at is null")
                .param("user", userId).param("now", Timestamp.from(now)).update();
    }

    public boolean withdraw(UUID token, Instant now) {
        return jdbc.sql("update marketing_consent set withdrawn_at = coalesce(withdrawn_at, :now) where token = :token")
                .param("token", token).param("now", Timestamp.from(now)).update() == 1;
    }

    public long count() {
        return jdbc.sql("select count(*) from marketing_consent where withdrawn_at is null").query(Long.class).single();
    }
}
