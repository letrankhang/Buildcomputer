package com.buildpc.promotion.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.buildpc.promotion.dto.CouponRequest;
import com.buildpc.promotion.dto.CouponScope;
import com.buildpc.promotion.dto.Schedule;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CouponStore {

    public record Coupon(long id, Schedule schedule, String code, Integer percent, Long amount, Long maxDiscount,
            long minOrder, CouponScope scope, List<Long> targetIds, Integer totalUses, Integer usesPerCustomer,
            int used) {
    }

    private static final String SELECT = "select * from coupon c join promotion p on p.id = c.promotion_id ";

    private final JdbcClient jdbc;

    public List<Coupon> all() {
        return jdbc.sql(SELECT + "order by p.id desc").query(CouponStore::read).list();
    }

    public Optional<Coupon> find(String code) {
        return jdbc.sql(SELECT + "where c.code = upper(:code)").param("code", code).query(CouponStore::read)
                .optional();
    }

    public void save(long id, CouponRequest coupon, List<Long> targetIds) {
        jdbc.sql("""
                insert into coupon (promotion_id, code, percent, amount, max_discount, min_order, scope, target_ids,
                                    total_uses, uses_per_customer)
                values (:id, upper(:code), :percent, :amount, :max, :min, :scope, cast(:targets as bigint[]), :total,
                        :each)
                on conflict (promotion_id) do update
                   set code = excluded.code, percent = excluded.percent, amount = excluded.amount,
                       max_discount = excluded.max_discount, min_order = excluded.min_order, scope = excluded.scope,
                       target_ids = excluded.target_ids, total_uses = excluded.total_uses,
                       uses_per_customer = excluded.uses_per_customer
                """).param("id", id).param("code", coupon.code()).param("percent", coupon.percent(), Types.INTEGER)
                .param("amount", coupon.amount(), Types.BIGINT).param("max", coupon.maxDiscount(), Types.BIGINT)
                .param("min", coupon.minOrder()).param("scope", coupon.scope().name())
                .param("targets", targetIds.stream().map(String::valueOf).collect(Collectors.joining(",", "{", "}")))
                .param("total", coupon.totalUses(), Types.INTEGER)
                .param("each", coupon.usesPerCustomer(), Types.INTEGER).update();
    }

    public int usedBy(long id, long userId) {
        return jdbc.sql("select count(*) from coupon_usage where promotion_id = :id and user_id = :user")
                .param("id", id).param("user", userId).query(Integer.class).single();
    }

    // Why: the update locks the coupon, so the uses of one customer are counted one order at a time.
    public boolean take(Coupon coupon, long userId, String orderCode, Instant now) {
        var free = jdbc.sql("""
                update coupon set used = used + 1
                 where promotion_id = :id and (total_uses is null or used < total_uses)
                """).param("id", coupon.id()).update() == 1;
        if (!free || coupon.usesPerCustomer() != null && usedBy(coupon.id(), userId) >= coupon.usesPerCustomer()) {
            return false;
        }
        jdbc.sql("""
                insert into coupon_usage (order_code, promotion_id, user_id, used_at) values (:order, :id, :user, :now)
                """).param("order", orderCode).param("id", coupon.id()).param("user", userId)
                .param("now", Timestamp.from(now)).update();
        return true;
    }

    public void giveBack(String orderCode, Instant now) {
        jdbc.sql("""
                with freed as (
                    delete from coupon_usage u using promotion p
                     where u.order_code = :order and p.id = u.promotion_id and p.ends_at > :now
                    returning u.promotion_id)
                update coupon set used = used - 1 where promotion_id in (select promotion_id from freed)
                """).param("order", orderCode).param("now", Timestamp.from(now)).update();
    }

    private static Coupon read(ResultSet row, int number) throws SQLException {
        return new Coupon(row.getLong("promotion_id"), PromotionStore.schedule(row), row.getString("code"),
                row.getObject("percent", Integer.class), row.getObject("amount", Long.class),
                row.getObject("max_discount", Long.class), row.getLong("min_order"),
                CouponScope.valueOf(row.getString("scope")), List.of((Long[]) row.getArray("target_ids").getArray()),
                row.getObject("total_uses", Integer.class), row.getObject("uses_per_customer", Integer.class),
                row.getInt("used"));
    }
}
