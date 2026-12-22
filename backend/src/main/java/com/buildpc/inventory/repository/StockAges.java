package com.buildpc.inventory.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

import com.buildpc.inventory.dto.StockAge;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class StockAges {

    private final JdbcClient jdbc;

    public List<StockAge> notMovedSince(Instant since, int limit) {
        return jdbc.sql("""
                select variant_id, sum(on_hand)::int as quantity, max(moved) as last_moved
                  from stock s
                  cross join lateral (select max(created_at) as moved from stock_movement m
                                       where m.variant_id = s.variant_id) movement
                 where on_hand > 0 and moved < :since
                 group by variant_id order by last_moved, variant_id limit :limit
                """).param("since", Timestamp.from(since)).param("limit", limit).query(StockAge.class).list();
    }
}
