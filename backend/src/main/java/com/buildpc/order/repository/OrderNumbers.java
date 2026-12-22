package com.buildpc.order.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import com.buildpc.order.dto.Buyer;
import com.buildpc.order.dto.BuyerCounts;
import com.buildpc.order.dto.CompletedOrder;
import com.buildpc.order.dto.OrderQueues;
import com.buildpc.order.dto.RevenuePeriod;
import com.buildpc.order.dto.RevenuePoint;
import com.buildpc.order.dto.SalesTotals;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OrderNumbers {

    private static final String SHOP_TIME = "at time zone 'Asia/Ho_Chi_Minh'";

    private static final int FETCH_SIZE = 500;
    private static final String COMPLETED = "status = 'COMPLETED' and completed_at >= :from and completed_at < :to";
    private static final String REFUNDED = "coalesce((select sum(r.amount) from refund r "
            + "where r.order_id = o.id and r.approved_at is not null), 0)";

    private final JdbcClient jdbc;

    public List<RevenuePoint> revenue(Instant from, Instant to, RevenuePeriod period) {
        return jdbc.sql("""
                select date_trunc(:unit, completed_at %s)::date as "from", count(*) as orders,
                       sum(subtotal - discount - coalesce((select sum(r.amount) from refund r
                            where r.order_id = o.id and r.approved_at is not null), 0))::bigint as revenue
                  from orders o
                 where status = 'COMPLETED' and completed_at >= :from and completed_at < :to
                 group by 1 order by 1
                """.formatted(SHOP_TIME)).param("unit", period.name().toLowerCase(Locale.ROOT))
                .param("from", Timestamp.from(from)).param("to", Timestamp.from(to))
                .query(RevenuePoint.class).list();
    }

    public SalesTotals totals(Instant from, Instant to) {
        return jdbc.sql("""
                select count(*) as orders, coalesce(sum(subtotal), 0)::bigint as goods,
                       coalesce(sum(discount), 0)::bigint as discounts,
                       coalesce(sum(%s), 0)::bigint as refunds,
                       coalesce(sum(shipping_fee), 0)::bigint as shipping_fees,
                       coalesce(sum(assembly_fee), 0)::bigint as assembly_fees
                  from orders o where %s
                """.formatted(REFUNDED, COMPLETED)).param("from", Timestamp.from(from))
                .param("to", Timestamp.from(to)).query(SalesTotals.class).single();
    }

    public BuyerCounts buyers(Instant from, Instant to) {
        return jdbc.sql("""
                select count(*) filter (where first >= :from) as first_time,
                       count(*) filter (where first < :from) as returning
                  from (select (select min(completed_at) from orders e
                                 where e.user_id = o.user_id and e.status = 'COMPLETED') as first
                          from orders o where %s group by user_id) buyer
                """.formatted(COMPLETED)).param("from", Timestamp.from(from)).param("to", Timestamp.from(to))
                .query(BuyerCounts.class).single();
    }

    public List<Buyer> topBuyers(Instant from, Instant to, int limit) {
        return jdbc.sql("""
                select user_id, count(*) as orders, sum(subtotal - discount - %s)::bigint as spent
                  from orders o where %s
                 group by user_id order by spent desc, user_id limit :limit
                """.formatted(REFUNDED, COMPLETED)).param("from", Timestamp.from(from))
                .param("to", Timestamp.from(to)).param("limit", limit).query(Buyer.class).list();
    }

    // Why: rows are read as they are used; a report may have more orders than fit in memory.
    public void eachCompleted(Instant from, Instant to, Consumer<CompletedOrder> use) {
        try (var rows = jdbc.sql("""
                select code, completed_at, (select sum(quantity) from order_item i where i.order_id = o.id) as items,
                       subtotal as goods, discount, shipping_fee, assembly_fee, total, %s as refunded, payment_method
                  from orders o where %s order by completed_at, id
                """.formatted(REFUNDED, COMPLETED)).withFetchSize(FETCH_SIZE).param("from", Timestamp.from(from))
                .param("to", Timestamp.from(to)).query(CompletedOrder.class).stream()) {
            rows.forEach(use);
        }
    }

    public OrderQueues queues() {
        return jdbc.sql("""
                select count(*) filter (where status = 'PENDING'
                                          and (payment_method = 'COD' or payment_status = 'PAID')) as to_confirm,
                       count(*) filter (where status = 'PROCESSING' and cancel_request is null) as to_ship,
                       count(*) filter (where cancel_request is not null) as cancel_requests,
                       (select count(*) from refund where approved_at is null) as refunds
                  from orders where status in ('PENDING', 'PROCESSING')
                """).query(OrderQueues.class).single();
    }

    public long placedSince(Instant from) {
        return jdbc.sql("select count(*) from orders where created_at >= :from").param("from", Timestamp.from(from))
                .query(Long.class).single();
    }
}
