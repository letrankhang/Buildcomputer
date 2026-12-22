package com.buildpc.promotion.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.buildpc.promotion.dto.Schedule;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ComboStore {

    public record Combo(long id, Schedule schedule, long discount, Map<Long, Integer> parts) {
    }

    private record Part(long promotionId, long variantId, int quantity) {
    }

    private final JdbcClient jdbc;

    public List<Combo> all() {
        return read("true", Instant.EPOCH);
    }

    public List<Combo> running(Instant now) {
        return read("p.active and p.starts_at <= :now and p.ends_at > :now", now);
    }

    public void save(long id, long discount, Map<Long, Integer> parts) {
        jdbc.sql("""
                insert into combo (promotion_id, discount) values (:id, :discount)
                on conflict (promotion_id) do update set discount = excluded.discount
                """).param("id", id).param("discount", discount).update();
        jdbc.sql("delete from combo_item where promotion_id = :id").param("id", id).update();
        parts.forEach((variantId, quantity) -> jdbc.sql("insert into combo_item values (:id, :variant, :quantity)")
                .param("id", id).param("variant", variantId).param("quantity", quantity).update());
    }

    private List<Combo> read(String which, Instant now) {
        var parts = jdbc.sql("select promotion_id, variant_id, quantity from combo_item order by variant_id")
                .query(Part.class).list().stream().collect(Collectors.groupingBy(Part::promotionId,
                        Collectors.toMap(Part::variantId, Part::quantity, Integer::sum, LinkedHashMap::new)));
        return jdbc.sql("select *, :now from combo c join promotion p on p.id = c.promotion_id where " + which
                        + " order by c.discount desc, p.id desc").param("now", Timestamp.from(now))
                .query((row, number) -> new Combo(row.getLong("promotion_id"), PromotionStore.schedule(row),
                        row.getLong("discount"), parts.get(row.getLong("promotion_id")))).list();
    }
}
