package com.buildpc.content.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.buildpc.content.dto.BannerRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BannerStore {

    public record Row(long id, String title, String link, String imageKey, int position, boolean active,
            Instant startsAt, Instant endsAt) {
    }

    private final JdbcClient jdbc;

    public long add(BannerRequest banner) {
        return with(jdbc.sql("""
                insert into banner (title, link, position, active, starts_at, ends_at)
                values (:title, :link, :position, :active, :starts, :ends) returning id
                """), banner).query(Long.class).single();
    }

    public boolean update(long id, BannerRequest banner) {
        return with(jdbc.sql("""
                update banner set title = :title, link = :link, position = :position, active = :active,
                       starts_at = :starts, ends_at = :ends
                 where id = :id
                """), banner).param("id", id).update() == 1;
    }

    public void image(long id, String key) {
        jdbc.sql("update banner set image_key = :key where id = :id").param("key", key).param("id", id).update();
    }

    public void delete(long id) {
        jdbc.sql("delete from banner where id = :id").param("id", id).update();
    }

    public Optional<Row> lock(long id) {
        return jdbc.sql("select * from banner where id = :id for update").param("id", id)
                .query(BannerStore::read).optional();
    }

    public List<Row> all() {
        return jdbc.sql("select * from banner order by position, id").query(BannerStore::read).list();
    }

    public List<Row> visible(Instant now, int limit) {
        return jdbc.sql("""
                select * from banner
                 where active and image_key is not null and (starts_at is null or starts_at <= :now)
                   and (ends_at is null or ends_at > :now)
                 order by position, id limit :limit
                """).param("now", Timestamp.from(now)).param("limit", limit).query(BannerStore::read).list();
    }

    private static JdbcClient.StatementSpec with(JdbcClient.StatementSpec sql, BannerRequest banner) {
        return sql.param("title", banner.title()).param("link", banner.link()).param("position", banner.position())
                .param("active", banner.active()).param("starts", time(banner.startsAt()), Types.TIMESTAMP)
                .param("ends", time(banner.endsAt()), Types.TIMESTAMP);
    }

    private static Timestamp time(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    private static Row read(ResultSet row, int number) throws SQLException {
        var starts = row.getTimestamp("starts_at");
        var ends = row.getTimestamp("ends_at");
        return new Row(row.getLong("id"), row.getString("title"), row.getString("link"), row.getString("image_key"),
                row.getInt("position"), row.getBoolean("active"), starts == null ? null : starts.toInstant(),
                ends == null ? null : ends.toInstant());
    }
}
