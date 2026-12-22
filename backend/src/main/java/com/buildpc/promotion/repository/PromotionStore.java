package com.buildpc.promotion.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;

import com.buildpc.promotion.dto.Schedule;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PromotionStore {

    private final JdbcClient jdbc;

    public long add(String kind, Schedule schedule, Instant now) {
        return bind(jdbc.sql("""
                insert into promotion (kind, name, starts_at, ends_at, active, created_at)
                values (:kind, :name, :from, :until, :active, :now) returning id
                """), kind, schedule).param("now", Timestamp.from(now)).query(Long.class).single();
    }

    public boolean change(long id, String kind, Schedule schedule) {
        return bind(jdbc.sql("""
                update promotion set name = :name, starts_at = :from, ends_at = :until, active = :active
                 where id = :id and kind = :kind
                """), kind, schedule).param("id", id).update() == 1;
    }

    static Schedule schedule(ResultSet row) throws SQLException {
        return new Schedule(row.getString("name"), row.getTimestamp("starts_at").toInstant(),
                row.getTimestamp("ends_at").toInstant(), row.getBoolean("active"));
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, String kind, Schedule schedule) {
        return sql.param("kind", kind).param("name", schedule.name().strip())
                .param("from", Timestamp.from(schedule.startsAt())).param("until", Timestamp.from(schedule.endsAt()))
                .param("active", schedule.active());
    }
}
