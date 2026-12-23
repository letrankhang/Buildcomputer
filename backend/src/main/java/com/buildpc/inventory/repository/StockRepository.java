package com.buildpc.inventory.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.buildpc.inventory.entity.Stock;
import com.buildpc.inventory.entity.StockId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface StockRepository extends JpaRepository<Stock, StockId> {

    // Why: an entity read earlier in the transaction would keep the amounts from before an update.
    @Query("""
            select new com.buildpc.inventory.repository.StockLevel(
                       s.id.warehouseId, s.id.variantId, s.onHand, s.reserved, s.lowThreshold)
              from Stock s
             where s.id.variantId in :variantIds
             order by s.id.warehouseId
            """)
    List<StockLevel> levels(Collection<Long> variantIds);

    @Query("""
            select s.id.variantId from Stock s
             group by s.id.variantId having sum(s.onHand - s.reserved) <= sum(s.lowThreshold)
            """)
    List<Long> findLowVariantIds();

    @Query("select s.id.variantId from Stock s where s.id.warehouseId = :warehouseId and s.onHand > 0")
    List<Long> findVariantIdsIn(long warehouseId);

    // Why: always the same order, so two changes of the same goods cannot wait for each other.
    @Query(nativeQuery = true, value = """
            select variant_id from stock where variant_id in (:variantIds) order by variant_id, warehouse_id for update
            """)
    List<Long> lockRows(Collection<Long> variantIds);

    @Modifying
    @Query(nativeQuery = true, value = """
            insert into stock (warehouse_id, variant_id) values (:warehouseId, :variantId) on conflict do nothing
            """)
    void addMissing(long warehouseId, long variantId);

    @Modifying
    @Query(nativeQuery = true, value = """
            insert into stock (warehouse_id, variant_id, low_threshold) values (:warehouseId, :variantId, :threshold)
            on conflict (warehouse_id, variant_id) do update set low_threshold = excluded.low_threshold
            """)
    void setThreshold(long warehouseId, long variantId, int threshold);

    // Why: returns the new amount, or nothing when it would fall below what orders hold.
    @Query(nativeQuery = true, value = """
            update stock set on_hand = on_hand + :change
             where warehouse_id = :warehouseId and variant_id = :variantId and on_hand + :change >= reserved
            returning on_hand
            """)
    Optional<Integer> change(long warehouseId, long variantId, int change);

    @Modifying
    @Query("""
            update Stock s set s.reserved = s.reserved + :quantity
             where s.id.warehouseId = :warehouseId and s.id.variantId = :variantId
               and s.onHand - s.reserved >= :quantity
            """)
    int reserve(long warehouseId, long variantId, int quantity);

    interface Held {

        Long getWarehouseId();

        Integer getQuantity();
    }

    // Why: one statement decides for all warehouses together, and holds either everything or nothing.
    @Query(nativeQuery = true, value = """
            with free as (
                select warehouse_id, on_hand - reserved as quantity from stock
                 where variant_id = :variantId order by warehouse_id for update
            ), queue as (
                select warehouse_id, quantity, sum(quantity) over () as total,
                       sum(quantity) over (order by warehouse_id <> :first, warehouse_id) - quantity as before
                  from free
            ), taken as (
                select warehouse_id, cast(least(quantity, :quantity - before) as int) as quantity from queue
                 where total >= :quantity and before < :quantity and quantity > 0
            )
            update stock s set reserved = s.reserved + taken.quantity from taken
             where s.variant_id = :variantId and s.warehouse_id = taken.warehouse_id
            returning s.warehouse_id as "warehouseId", taken.quantity as "quantity"
            """)
    List<Held> reserveAnywhere(long first, long variantId, int quantity);

    @Modifying
    @Query("""
            update Stock s set s.reserved = s.reserved - :quantity
             where s.id.warehouseId = :warehouseId and s.id.variantId = :variantId and s.reserved >= :quantity
            """)
    int release(long warehouseId, long variantId, int quantity);
}
