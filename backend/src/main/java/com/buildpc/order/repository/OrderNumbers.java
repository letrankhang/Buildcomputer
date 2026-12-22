package com.buildpc.order.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import com.buildpc.order.dto.OrderQueues;
import com.buildpc.order.dto.RevenuePeriod;
import com.buildpc.order.dto.RevenuePoint;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class OrderNumbers {

    private static final String SHOP_TIME = "at time zone 'Asia/Ho_Chi_Minh'";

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
