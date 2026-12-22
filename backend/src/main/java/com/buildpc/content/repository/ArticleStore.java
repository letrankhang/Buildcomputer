package com.buildpc.content.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.buildpc.content.dto.ArticleRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ArticleStore {

    public record Row(long id, String title, String slug, String summary, String content, String coverKey,
            boolean published, Instant publishedAt, Instant updatedAt) {
    }

    private final JdbcClient jdbc;

    public long add(ArticleRequest article, String slug, Instant now) {
        return jdbc.sql("""
                insert into article (title, slug, summary, content, published, published_at, created_at, updated_at)
                values (:title, :slug, :summary, :content, :published, case when :published then cast(:now as timestamptz) end, :now, :now)
                returning id
                """).param("title", article.title()).param("slug", slug).param("summary", article.summary())
                .param("content", article.content()).param("published", article.published())
                .param("now", Timestamp.from(now)).query(Long.class).single();
    }

    public boolean update(long id, ArticleRequest article, Instant now) {
        return jdbc.sql("""
                update article set title = :title, summary = :summary, content = :content, published = :published,
                       published_at = case when :published then coalesce(published_at, :now) else published_at end,
                       updated_at = :now
                 where id = :id
                """).param("title", article.title()).param("summary", article.summary())
                .param("content", article.content()).param("published", article.published())
                .param("now", Timestamp.from(now)).param("id", id).update() == 1;
    }

    public void cover(long id, String key) {
        jdbc.sql("update article set cover_key = :key where id = :id").param("key", key).param("id", id).update();
    }

    public void delete(long id) {
        jdbc.sql("delete from article where id = :id").param("id", id).update();
    }

    public Optional<Row> lock(long id) {
        return jdbc.sql("select * from article where id = :id for update").param("id", id)
                .query(ArticleStore::read).optional();
    }

    public Optional<Row> find(long id) {
        return jdbc.sql("select * from article where id = :id").param("id", id).query(ArticleStore::read).optional();
    }

    public Optional<Row> published(String slug) {
        return jdbc.sql("select * from article where slug = :slug and published").param("slug", slug)
                .query(ArticleStore::read).optional();
    }

    public List<Row> published(int page, int size) {
        return jdbc.sql("""
                select * from article where published order by published_at desc, id desc limit :size offset :skip
                """).param("size", size).param("skip", (long) page * size).query(ArticleStore::read).list();
    }

    public long countPublished() {
        return jdbc.sql("select count(*) from article where published").query(Long.class).single();
    }

    public List<Row> all(int page, int size) {
        return jdbc.sql("select * from article order by id desc limit :size offset :skip")
                .param("size", size).param("skip", (long) page * size).query(ArticleStore::read).list();
    }

    public long count() {
        return jdbc.sql("select count(*) from article").query(Long.class).single();
    }

    private static Row read(ResultSet row, int number) throws SQLException {
        var publishedAt = row.getTimestamp("published_at");
        return new Row(row.getLong("id"), row.getString("title"), row.getString("slug"), row.getString("summary"),
                row.getString("content"), row.getString("cover_key"), row.getBoolean("published"),
                publishedAt == null ? null : publishedAt.toInstant(), row.getTimestamp("updated_at").toInstant());
    }
}
