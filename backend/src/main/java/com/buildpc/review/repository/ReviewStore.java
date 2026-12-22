package com.buildpc.review.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.buildpc.review.dto.Rating;
import com.buildpc.review.dto.ReviewResponse;
import com.buildpc.review.dto.ReviewStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ReviewStore {

    public record Item(long id, long variantId, long productId) {
    }

    public record Row(ReviewResponse review, ReviewStatus status, long variantId, String orderCode, long productId) {
    }

    private static final String SELECT = """
            select r.*, e.variant_id, e.order_code from review r join review_eligibility e on e.id = r.eligibility_id
            """;

    private final JdbcClient jdbc;

    public void allow(String orderCode, long userId, long variantId, long productId) {
        jdbc.sql("""
                insert into review_eligibility (order_code, variant_id, product_id, user_id)
                values (:order, :variant, :product, :user) on conflict do nothing
                """).param("order", orderCode).param("variant", variantId).param("product", productId)
                .param("user", userId).update();
    }

    public List<Item> waiting(long userId, String orderCode) {
        return jdbc.sql("""
                select id, variant_id, product_id from review_eligibility e
                 where user_id = :user and order_code = :order
                   and not exists (select 1 from review r where r.eligibility_id = e.id)
                 order by id
                """).param("user", userId).param("order", orderCode).query(Item.class).list();
    }

    public Optional<Item> item(long id, long userId) {
        return jdbc.sql("select id, variant_id, product_id from review_eligibility where id = :id and user_id = :user")
                .param("id", id).param("user", userId).query(Item.class).optional();
    }

    public boolean add(Item item, String author, int rating, String content, Instant now) {
        return jdbc.sql("""
                insert into review (eligibility_id, product_id, author, rating, content, status, created_at)
                values (:item, :product, :author, :rating, :content, 'PENDING', :now) on conflict do nothing
                """).param("item", item.id()).param("product", item.productId()).param("author", author)
                .param("rating", rating).param("content", content).param("now", Timestamp.from(now)).update() == 1;
    }

    public List<Row> approved(long productId, int page, int size) {
        return page("where r.product_id = :value and r.status = 'APPROVED'", productId, page, size);
    }

    public List<Row> withStatus(ReviewStatus status, int page, int size) {
        return page("where r.status = :value", status.name(), page, size);
    }

    public long count(ReviewStatus status) {
        return jdbc.sql("select count(*) from review where status = :status").param("status", status.name())
                .query(Long.class).single();
    }

    public Rating rating(long productId) {
        return jdbc.sql("""
                select coalesce(round(avg(rating), 1), 0)::float8 as average, count(*)::int as count
                  from review where product_id = :product and status = 'APPROVED'
                """).param("product", productId).query(Rating.class).single();
    }

    public Optional<Row> lock(long id) {
        return jdbc.sql(SELECT + "where r.id = :id for update of r").param("id", id).query(ReviewStore::read)
                .optional();
    }

    public void setStatus(long id, ReviewStatus status) {
        jdbc.sql("update review set status = :status where id = :id").param("status", status.name()).param("id", id)
                .update();
    }

    public void setReply(long id, String reply, Instant now) {
        jdbc.sql("update review set reply = :reply, replied_at = :now where id = :id").param("reply", reply)
                .param("now", Timestamp.from(now)).param("id", id).update();
    }

    private List<Row> page(String where, Object value, int page, int size) {
        return jdbc.sql(SELECT + where + " order by r.id desc limit :size offset :skip").param("value", value)
                .param("size", size).param("skip", (long) page * size).query(ReviewStore::read).list();
    }

    private static Row read(ResultSet row, int number) throws SQLException {
        return new Row(new ReviewResponse(row.getLong("id"), row.getString("author"), row.getInt("rating"),
                row.getString("content"), row.getTimestamp("created_at").toInstant(), row.getString("reply")),
                ReviewStatus.valueOf(row.getString("status")), row.getLong("variant_id"),
                row.getString("order_code"), row.getLong("product_id"));
    }
}
