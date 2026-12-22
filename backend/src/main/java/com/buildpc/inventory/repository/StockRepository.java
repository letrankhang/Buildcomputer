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
            select new com.buildpc.inventory.repository.StockLevel(s.id.variantId, s.onHand, s.reserved, s.lowThreshold)
              from Stock s
             where s.id.warehouseId = :warehouseId and s.id.variantId in :variantIds
            """)
    List<StockLevel> levels(long warehouseId, Collection<Long> variantIds);

    @Query("""
            select s.id.variantId from Stock s
             where s.id.warehouseId = :warehouseId and s.onHand - s.reserved <= s.lowThreshold
            """)
    List<Long> findLowVariantIds(long warehouseId);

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

    @Modifying
    @Query("""
            update Stock s set s.reserved = s.reserved - :quantity
             where s.id.warehouseId = :warehouseId and s.id.variantId = :variantId and s.reserved >= :quantity
            """)
    int release(long warehouseId, long variantId, int quantity);
}
