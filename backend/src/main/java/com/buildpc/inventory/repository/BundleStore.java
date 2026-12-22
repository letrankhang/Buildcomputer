package com.buildpc.inventory.repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BundleStore {

    private record Component(long bundleId, long componentId, int quantity) {
    }

    private static final String PARTS = "select bundle_id, component_id, quantity from bundle_component ";

    private final JdbcClient jdbc;

    public Map<Long, Map<Long, Integer>> all() {
        return grouped(jdbc.sql(PARTS).query(Component.class).list());
    }

    public Map<Long, Map<Long, Integer>> of(Collection<Long> variantIds) {
        return variantIds.isEmpty() ? Map.of() : grouped(jdbc.sql(PARTS + "where bundle_id in (:ids)")
                .param("ids", variantIds).query(Component.class).list());
    }

    // Why: the parts of a computer must not change while an order takes them.
    public Map<Long, Map<Long, Integer>> hold(Collection<Long> variantIds) {
        return grouped(jdbc.sql(PARTS + "where bundle_id in (:ids) order by bundle_id, component_id for share")
                .param("ids", variantIds).query(Component.class).list());
    }

    public boolean isComponent(long variantId) {
        return jdbc.sql("select exists (select from bundle_component where component_id = :id)")
                .param("id", variantId).query(Boolean.class).single();
    }

    public void replace(long bundleId, Map<Long, Integer> components) {
        delete(bundleId);
        components.forEach((component, quantity) -> jdbc.sql("""
                insert into bundle_component (bundle_id, component_id, quantity) values (:bundle, :component, :quantity)
                """).param("bundle", bundleId).param("component", component).param("quantity", quantity).update());
    }

    public void delete(long bundleId) {
        jdbc.sql("delete from bundle_component where bundle_id = :id").param("id", bundleId).update();
    }

    public void open(String reference, Collection<Long> variantIds) {
        variantIds.forEach(id -> jdbc.sql("""
                insert into open_sale (reference, variant_id) values (:reference, :id) on conflict do nothing
                """).param("reference", reference).param("id", id).update());
    }

    public void close(String reference) {
        jdbc.sql("delete from open_sale where reference = :reference").param("reference", reference).update();
    }

    public boolean isOpen(long variantId) {
        return jdbc.sql("select exists (select from open_sale where variant_id = :id)").param("id", variantId)
                .query(Boolean.class).single();
    }

    // Why: waits for the orders that take this computer right now.
    public void lock(long variantId) {
        jdbc.sql(PARTS + "where bundle_id = :id for update").param("id", variantId).query(Component.class).list();
    }

    private static Map<Long, Map<Long, Integer>> grouped(List<Component> components) {
        return components.stream().collect(Collectors.groupingBy(Component::bundleId,
                Collectors.toMap(Component::componentId, Component::quantity)));
    }
}
