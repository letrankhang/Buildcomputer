package com.buildpc.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import com.buildpc.IntegrationTest;
import com.buildpc.common.exception.ApiException;
import com.buildpc.inventory.service.StockService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class ReservationConcurrencyTest {

    @Autowired JdbcTemplate jdbc;
    @Autowired StockService stocks;
    @Autowired TransactionTemplate transactions;

    private final String mark = UUID.randomUUID().toString();
    private long first;
    private long second;

    @BeforeEach
    void setUp() {
        first = variant("a");
        second = variant("b");
    }

    @AfterEach
    void tearDown() {
        jdbc.update("delete from stock_reservation where reference like ?", mark.substring(0, 20) + "%");
        jdbc.update("delete from open_sale");
        jdbc.update("delete from stock where warehouse_id in (select id from warehouse where name = ?)", mark);
        jdbc.update("delete from warehouse where name = ?", mark);
        jdbc.update("delete from product_variant where sku like ?", "%" + mark);
        jdbc.update("delete from product where slug like ?", "%" + mark);
        jdbc.update("delete from brand where slug like ?", "%" + mark);
    }

    @Test
    void a_hundred_buyers_of_ten_items_get_exactly_ten() throws Exception {
        assertThat(successes(100, i -> Map.of(first, 1))).isEqualTo(10);
        assertThat(stocks.available(List.of(first))).containsEntry(first, 0);
    }

    @Test
    void orders_of_the_same_items_never_block_each_other_or_keep_a_part() throws Exception {
        jdbc.update("update stock set on_hand = 6 where variant_id = ?", second);
        assertThat(successes(40, i -> i % 2 == 0 ? Map.of(first, 1, second, 1) : Map.of(second, 1, first, 1)))
                .isEqualTo(6);
        assertThat(stocks.available(List.of(first, second))).containsEntry(first, 4).containsEntry(second, 0);
    }

    @Test
    void two_warehouses_together_never_sell_more_than_they_have() throws Exception {
        var other = jdbc.queryForObject("insert into warehouse (name) values (?) returning id", Long.class, mark);
        jdbc.update("insert into stock (warehouse_id, variant_id, on_hand) values (?, ?, 5), (?, ?, 11)",
                other, first, other, second);
        assertThat(successes(80, i -> i % 2 == 0 ? Map.of(first, 2, second, 1) : Map.of(first, 1, second, 2)))
                .isBetween(9L, 11L);
        assertThat(stocks.available(List.of(first)).get(first)).isBetween(0, 1);
        assertThat(jdbc.queryForObject("select sum(quantity) from stock_reservation where variant_id = ?",
                Integer.class, first)).isEqualTo(15 - stocks.available(List.of(first)).get(first));
    }

    private long successes(int buyers, java.util.function.IntFunction<Map<Long, Integer>> order) throws Exception {
        try (var threads = Executors.newFixedThreadPool(buyers)) {
            var tasks = IntStream.range(0, buyers).<Callable<Boolean>>mapToObj(i -> () -> {
                try {
                    transactions.executeWithoutResult(status ->
                            stocks.reserve(mark.substring(0, 20) + i, order.apply(i)));
                    return true;
                } catch (ApiException e) {
                    assertThat(e.code()).isEqualTo("STOCK_NOT_ENOUGH");
                    return false;
                }
            }).toList();
            long successes = 0;
            for (var result : threads.invokeAll(tasks)) {
                successes += result.get() ? 1 : 0;
            }
            return successes;
        }
    }

    private long variant(String code) {
        var key = code + mark;
        var id = jdbc.queryForObject("""
                with b as (insert into brand (name, slug, active) values ('B', ?, true) returning id),
                     p as (insert into product (category_id, brand_id, name, slug, description, warranty_months,
                                                warranty_policy, active, created_at, version)
                           select (select id from category where slug = 'phu-kien'), b.id, 'P', ?, '', 0, '', false,
                                  now(), 0 from b returning id)
                insert into product_variant (product_id, sku, name, specs, list_price, position, active, coming_soon, search_text, version)
                select p.id, ?, '', '{}', 1000, 1, true, false, '', 0 from p returning id
                """, Long.class, key, key, key);
        jdbc.update("insert into stock (warehouse_id, variant_id, on_hand) select min(id), ?, 10 from warehouse", id);
        return id;
    }
}
