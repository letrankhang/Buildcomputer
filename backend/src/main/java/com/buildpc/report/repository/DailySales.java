package com.buildpc.report.repository;

import java.time.LocalDate;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DailySales {

    public record Sold(long variantId, long quantity, long revenue) {
    }

    private final JdbcClient jdbc;

    public void add(LocalDate day, long variantId, int quantity, long revenue) {
        jdbc.sql("""
                insert into daily_sales as d (day, variant_id, quantity, revenue)
                values (:day, :variant, :quantity, :revenue)
                on conflict (day, variant_id) do update
                   set quantity = d.quantity + excluded.quantity, revenue = d.revenue + excluded.revenue
                """).param("day", day).param("variant", variantId).param("quantity", quantity)
                .param("revenue", revenue).update();
    }

    public List<Sold> best(LocalDate from, LocalDate to, int limit) {
        return jdbc.sql("""
                select variant_id, sum(quantity)::bigint as quantity, sum(revenue)::bigint as revenue
                  from daily_sales where day between :from and :to
                 group by variant_id order by quantity desc, revenue desc, variant_id limit :limit
                """).param("from", from).param("to", to).param("limit", limit).query(Sold.class).list();
    }
}
