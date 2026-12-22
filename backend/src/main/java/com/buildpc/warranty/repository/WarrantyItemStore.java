package com.buildpc.warranty.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class WarrantyItemStore {

    public record NewItem(String orderCode, long userId, String phone, long documentId, long variantId, String name,
            String serial, int quantity, Long unitPaid, LocalDate soldOn, LocalDate warrantyUntil) {
    }

    public record Item(long id, String orderCode, long userId, String phone, long documentId, long variantId,
            String name, String serial, int quantity, Long unitPaid, LocalDate soldOn, LocalDate warrantyUntil,
            boolean active, Long replaces, Long openTicket) {
    }

    private static final String SELECT = """
            select i.*, (select t.id from warranty_ticket t
                          where t.item_id = i.id and t.status in ('RECEIVED', 'PROCESSING')) as open_ticket
              from warranty_item i
            """;

    private final JdbcClient jdbc;

    public void add(NewItem item) {
        jdbc.sql("""
                insert into warranty_item (order_code, user_id, phone, document_id, variant_id, name, serial, quantity,
                                           unit_paid, sold_on, warranty_until)
                values (:orderCode, :userId, :phone, :documentId, :variantId, :name, :serial, :quantity, :unitPaid,
                        :soldOn, :warrantyUntil)
                """).paramSource(item).update();
    }

    public List<Item> ofOrder(String orderCode, long userId) {
        return jdbc.sql(SELECT + "where i.order_code = :order and i.user_id = :user and i.active order by i.id")
                .param("order", orderCode).param("user", userId).query(Item.class).list();
    }

    public List<Item> search(String text, int size) {
        return jdbc.sql(SELECT + """
                 where i.serial = upper(:text) or i.order_code = upper(:text) or i.phone = :phone
                 order by i.active desc, i.id desc limit :size
                """).param("text", text).param("phone", text.replaceAll("[ .-]", "")).param("size", size)
                .query(Item.class).list();
    }

    public Optional<Item> find(long id) {
        return jdbc.sql(SELECT + "where i.id = :id").param("id", id).query(Item.class).optional();
    }

    public Optional<Item> lock(long id) {
        return jdbc.sql(SELECT + "where i.id = :id for update of i").param("id", id).query(Item.class).optional();
    }

    public void take(Item item, int quantity) {
        jdbc.sql("""
                update warranty_item set active = quantity > :taken, quantity = greatest(quantity - :taken, 1)
                 where id = :id
                """).param("taken", quantity).param("id", item.id()).update();
    }

    public void replace(Item item, String newSerial) {
        jdbc.sql("update warranty_item set active = false where id = :id").param("id", item.id()).update();
        jdbc.sql("""
                insert into warranty_item (order_code, user_id, phone, document_id, variant_id, name, serial, quantity,
                                           unit_paid, sold_on, warranty_until, replaces)
                select order_code, user_id, phone, document_id, variant_id, name, :serial, quantity, unit_paid,
                       sold_on, warranty_until, id
                  from warranty_item where id = :id
                """).param("serial", newSerial.toUpperCase(Locale.ROOT)).param("id", item.id()).update();
    }
}
