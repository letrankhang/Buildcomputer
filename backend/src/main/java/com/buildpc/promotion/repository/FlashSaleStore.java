package com.buildpc.promotion.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.buildpc.promotion.dto.FlashUse;
import com.buildpc.promotion.dto.Schedule;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FlashSaleStore {

    public record Item(long promotionId, Schedule schedule, long variantId, long price, int quantity, int sold) {
    }

    private static final String SELECT = "select * from flash_sale_item i join promotion p on p.id = i.promotion_id ";

    private final JdbcClient jdbc;

    public List<Item> all() {
        return jdbc.sql(SELECT + "order by p.id desc, i.variant_id").query(FlashSaleStore::read).list();
    }

    public List<Item> running(Instant now) {
        return jdbc.sql(SELECT + """
                where p.active and p.starts_at <= :now and p.ends_at > :now and i.sold < i.quantity order by i.price
                """).param("now", Timestamp.from(now)).query(FlashSaleStore::read).list();
    }

    public boolean overlaps(long id, Schedule schedule, Collection<Long> variantIds) {
        return jdbc.sql("select exists (" + SELECT + """
                where p.active and p.id <> :id and p.starts_at < :until and p.ends_at > :from
                  and i.variant_id in (:variants))
                """).param("id", id).param("from", Timestamp.from(schedule.startsAt()))
                .param("until", Timestamp.from(schedule.endsAt())).param("variants", variantIds)
                .query(Boolean.class).single();
    }

    public void put(long id, long variantId, long price, int quantity) {
        jdbc.sql("""
                insert into flash_sale_item (promotion_id, variant_id, price, quantity)
                values (:id, :variant, :price, :quantity)
                on conflict (promotion_id, variant_id) do update
                   set price = excluded.price, quantity = excluded.quantity
                """).param("id", id).param("variant", variantId).param("price", price).param("quantity", quantity)
                .update();
    }

    public void keepOnly(long id, Collection<Long> variantIds) {
        jdbc.sql("delete from flash_sale_item where promotion_id = :id and variant_id not in (:variants)")
                .param("id", id).param("variants", variantIds).update();
    }

    public Optional<Integer> take(FlashUse use, String orderCode) {
        return jdbc.sql("""
                with taken as (
                    update flash_sale_item set sold = sold + :quantity
                     where promotion_id = :id and variant_id = :variant and sold + :quantity <= quantity
                    returning promotion_id, variant_id, quantity - sold as remaining),
                noted as (
                    insert into flash_sale_use (order_code, variant_id, promotion_id, quantity)
                    select :order, variant_id, promotion_id, :quantity from taken)
                select remaining from taken
                """).param("quantity", use.quantity()).param("id", use.promotionId())
                .param("variant", use.variantId()).param("order", orderCode).query(Integer.class).optional();
    }

    public boolean giveBack(String orderCode) {
        return jdbc.sql("""
                with freed as (delete from flash_sale_use where order_code = :order
                               returning promotion_id, variant_id, quantity)
                update flash_sale_item i set sold = i.sold - freed.quantity from freed
                 where i.promotion_id = freed.promotion_id and i.variant_id = freed.variant_id
                """).param("order", orderCode).update() > 0;
    }

    private static Item read(ResultSet row, int number) throws SQLException {
        return new Item(row.getLong("promotion_id"), PromotionStore.schedule(row), row.getLong("variant_id"),
                row.getLong("price"), row.getInt("quantity"), row.getInt("sold"));
    }
}
