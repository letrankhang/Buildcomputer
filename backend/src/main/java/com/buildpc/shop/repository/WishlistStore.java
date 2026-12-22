package com.buildpc.shop.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WishlistStore {

    private final JdbcClient jdbc;

    public List<Long> of(long userId) {
        return jdbc.sql("select product_id from wishlist_item where user_id = :user order by created_at desc, product_id")
                .param("user", userId).query(Long.class).list();
    }

    public void add(long userId, long productId, Instant now) {
        jdbc.sql("insert into wishlist_item values (:user, :product, :now) on conflict do nothing")
                .param("user", userId).param("product", productId).param("now", Timestamp.from(now)).update();
    }

    public void remove(long userId, long productId) {
        jdbc.sql("delete from wishlist_item where user_id = :user and product_id = :product").param("user", userId)
                .param("product", productId).update();
    }
}
