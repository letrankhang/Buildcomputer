package com.buildpc.product.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.common.text.PlainText;
import com.buildpc.product.dto.FlashPrice;
import com.buildpc.product.dto.ShelfCount;
import com.buildpc.product.dto.ShelfFilter;
import com.buildpc.product.dto.ShelfSort;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Repository
@RequiredArgsConstructor
public class ShelfQuery {

    private static final int MAX_WORDS = 8;
    private static final TypeReference<Map<String, Object>> SPECS = new TypeReference<>() {
    };
    private static final String PRICE = """
            least(f.price, case when v.sale_price is not null and :now >= v.sale_from and :now < v.sale_until
                                then v.sale_price else v.list_price end)""";
    private static final Map<ShelfSort, String> ORDER = Map.of(
            ShelfSort.NEWEST, "p.id desc",
            ShelfSort.CHEAPEST, "price, p.id desc",
            ShelfSort.DEAREST, "price desc, p.id desc");

    public record Row(long id, long categoryId, String name, String slug, long price, long listPrice, String imageKey,
            List<Long> variantIds, Map<String, Object> specs, long total) {
    }

    private final JdbcClient jdbc;
    private final JsonMapper json;

    public List<Row> search(ShelfFilter filter, Instant now, Map<Long, FlashPrice> flash, int page, int size) {
        var values = new HashMap<String, Object>();
        values.put("now", Timestamp.from(now));
        values.put("flash", flash.entrySet().stream().map(each -> "[" + each.getKey() + "," + each.getValue().price()
                + "]").collect(Collectors.joining(",", "[", "]")));
        values.put("size", size);
        values.put("skip", (long) page * size);
        var where = conditions(filter, values);
        return jdbc.sql("""
                select p.id, p.category_id, p.name, p.slug, min(%1$s) as price,
                       (array_agg(v.list_price order by %1$s, v.id))[1] as list_price,
                       (array_agg(v.specs order by %1$s, v.id))[1] as specs,
                       (select i.file_key from product_image i where i.product_id = p.id
                         order by i.position, i.id limit 1) as image_key,
                       array_agg(v.id) as variant_ids, count(*) over () as total
                  from product p join product_variant v on v.product_id = p.id
                  left join (select (e ->> 0)::bigint as variant_id, (e ->> 1)::bigint as price
                               from jsonb_array_elements(cast(:flash as jsonb)) e) f on f.variant_id = v.id
                 where %2$s
                 group by p.id
                 order by %3$s
                 limit :size offset :skip
                """.formatted(PRICE, where, ORDER.get(filter.sort()))).params(values).query((row, number) ->
                new Row(row.getLong("id"), row.getLong("category_id"), row.getString("name"), row.getString("slug"),
                        row.getLong("price"), row.getLong("list_price"), row.getString("image_key"),
                        List.of((Long[]) row.getArray("variant_ids").getArray()),
                        json.readValue(row.getString("specs"), SPECS), row.getLong("total"))).list();
    }

    public List<ShelfCount> brands(Collection<Long> categoryIds) {
        return jdbc.sql("""
                select '' as key, p.brand_id::text as value, count(distinct p.id) as count
                  from product p join product_variant v on v.product_id = p.id
                 where p.active and v.active and p.category_id in (:categories)
                 group by p.brand_id
                """).param("categories", categoryIds).query(ShelfCount.class).list();
    }

    public List<ShelfCount> specs(Collection<Long> categoryIds, Collection<String> codes) {
        return jdbc.sql("""
                select s.key, single.value #>> '{}' as value, count(distinct p.id) as count
                  from product p
                  join product_variant v on v.product_id = p.id
                 cross join lateral jsonb_each(v.specs) s
                 cross join lateral jsonb_array_elements(
                       case jsonb_typeof(s.value) when 'array' then s.value else jsonb_build_array(s.value) end) single
                 where p.active and v.active and p.category_id in (:categories) and s.key in (:codes)
                 group by s.key, single.value
                """).param("categories", categoryIds).param("codes", codes).query(ShelfCount.class).list();
    }

    private static String conditions(ShelfFilter filter, Map<String, Object> values) {
        var all = new ArrayList<>(List.of("p.active", "v.active", "p.category_id in (:categories)"));
        values.put("categories", filter.categoryIds());
        if (!filter.brandIds().isEmpty()) {
            all.add("p.brand_id in (:brands)");
            values.put("brands", filter.brandIds());
        }
        if (!filter.productIds().isEmpty()) {
            all.add("p.id in (:products)");
            values.put("products", filter.productIds());
        }
        if (filter.minPrice() != null) {
            all.add(PRICE + " >= :minPrice");
            values.put("minPrice", filter.minPrice());
        }
        if (filter.maxPrice() != null) {
            all.add(PRICE + " <= :maxPrice");
            values.put("maxPrice", filter.maxPrice());
        }
        Stream.of(PlainText.fold(filter.text()).split("\\s+")).filter(word -> !word.isEmpty()).limit(MAX_WORDS)
                .forEach(word -> {
                    var name = "word" + values.size();
                    all.add("v.search_text like :" + name + " escape '\\'");
                    values.put(name, "%" + word.replaceAll("([\\\\%_])", "\\\\$1") + "%");
                });
        for (var choices : filter.specJson().values()) {
            var any = new ArrayList<String>();
            for (var json : choices) {
                var name = "spec" + values.size();
                any.add("v.specs @> cast(:" + name + " as jsonb)");
                values.put(name, json);
            }
            all.add("(" + String.join(" or ", any) + ")");
        }
        return String.join(" and ", all);
    }
}
