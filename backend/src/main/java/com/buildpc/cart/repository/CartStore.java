package com.buildpc.cart.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CartStore {

    public record Item(long variantId, int quantity) {
    }

    private record AssemblyPart(long assemblyId, long variantId, int quantity) {
    }

    private final JdbcClient jdbc;

    public long openForUser(long userId, Instant now) {
        return jdbc.sql("""
                insert into cart (user_id, updated_at) values (:user, :now)
                on conflict (user_id) do update set updated_at = excluded.updated_at returning id
                """).param("user", userId).param("now", Timestamp.from(now)).query(Long.class).single();
    }

    public long openForGuest(String keyHash, Instant now) {
        return jdbc.sql("""
                insert into cart (guest_key_hash, updated_at) values (:key, :now)
                on conflict (guest_key_hash) do update set updated_at = excluded.updated_at returning id
                """).param("key", keyHash).param("now", Timestamp.from(now)).query(Long.class).single();
    }

    public Optional<Long> ofUser(long userId) {
        return jdbc.sql("select id from cart where user_id = :user").param("user", userId).query(Long.class).optional();
    }

    public Optional<Long> ofGuest(String keyHash) {
        return jdbc.sql("select id from cart where guest_key_hash = :key").param("key", keyHash).query(Long.class)
                .optional();
    }

    public List<Item> takeGuestItems(String keyHash) {
        var cart = jdbc.sql("select id from cart where guest_key_hash = :key for update").param("key", keyHash)
                .query(Long.class).optional();
        var items = cart.map(this::items).orElse(List.of());
        cart.ifPresent(id -> jdbc.sql("delete from cart where id = :id").param("id", id).update());
        return items;
    }

    public List<Item> items(long cartId) {
        return jdbc.sql("""
                select variant_id, quantity from cart_item where cart_id = :cart order by added_at, variant_id
                """).param("cart", cartId).query(Item.class).list();
    }

    public void put(long cartId, long variantId, int quantity, Instant now) {
        jdbc.sql("""
                insert into cart_item (cart_id, variant_id, quantity, added_at)
                values (:cart, :variant, :quantity, :now)
                on conflict (cart_id, variant_id) do update set quantity = excluded.quantity
                """).param("cart", cartId).param("variant", variantId).param("quantity", quantity)
                .param("now", Timestamp.from(now)).update();
    }

    public void remove(long cartId, Collection<Long> variantIds) {
        jdbc.sql("delete from cart_item where cart_id = :cart and variant_id in (:variants)")
                .param("cart", cartId).param("variants", variantIds).update();
    }

    public SortedMap<Long, Map<Long, Integer>> assemblies(long cartId) {
        return jdbc.sql("""
                select p.assembly_id, p.variant_id, p.quantity
                  from cart_assembly a join cart_assembly_part p on p.assembly_id = a.id where a.cart_id = :cart
                """).param("cart", cartId).query(AssemblyPart.class).list().stream()
                .collect(Collectors.groupingBy(AssemblyPart::assemblyId, TreeMap::new,
                        Collectors.toMap(AssemblyPart::variantId, AssemblyPart::quantity)));
    }

    public void addAssembly(long cartId, Map<Long, Integer> parts) {
        var id = jdbc.sql("insert into cart_assembly (cart_id) values (:cart) returning id").param("cart", cartId)
                .query(Long.class).single();
        parts.forEach((variant, quantity) -> jdbc.sql("""
                insert into cart_assembly_part (assembly_id, variant_id, quantity) values (:id, :variant, :quantity)
                """).param("id", id).param("variant", variant).param("quantity", quantity).update());
    }

    public void removeAssembly(long cartId, long id) {
        jdbc.sql("delete from cart_assembly where cart_id = :cart and id = :id").param("cart", cartId)
                .param("id", id).update();
    }

    public void deleteGuestCartsBefore(Instant time) {
        jdbc.sql("delete from cart where user_id is null and updated_at < :time")
                .param("time", Timestamp.from(time)).update();
    }
}
