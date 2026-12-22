package com.buildpc.inventory.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.buildpc.common.web.PageResponse;
import com.buildpc.inventory.dto.StockResponse;
import com.buildpc.inventory.entity.ReservationId;
import com.buildpc.inventory.entity.StockReservation;
import com.buildpc.inventory.repository.StockLevel;
import com.buildpc.inventory.repository.StockRepository;
import com.buildpc.inventory.repository.StockReservationRepository;
import com.buildpc.inventory.repository.WarehouseRepository;
import com.buildpc.product.dto.VariantInfo;
import com.buildpc.product.service.VariantCatalog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StockService {

    private final StockRepository stocks;
    private final StockReservationRepository reservations;
    private final WarehouseRepository warehouses;
    private final VariantCatalog catalog;

    @Transactional(readOnly = true)
    public PageResponse<StockResponse> search(String text, boolean onlyLow, int page, int size) {
        var warehouse = warehouseId();
        var found = catalog.search(text, onlyLow ? stocks.findLowVariantIds(warehouse) : null, page, size);
        var known = byVariant(found.items().stream().map(VariantInfo::id).toList());
        var items = found.items().stream().map(variant -> toResponse(variant, known.get(variant.id()))).toList();
        return new PageResponse<>(items, page, size, found.total());
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> available(Collection<Long> variantIds) {
        var known = byVariant(variantIds);
        return variantIds.stream().distinct().collect(Collectors.toMap(Function.identity(),
                id -> known.containsKey(id) ? known.get(id).available() : 0));
    }

    @Transactional
    public void setThreshold(long variantId, int threshold) {
        if (catalog.describe(List.of(variantId)).isEmpty()) {
            throw InventoryException.notFound("biến thể này");
        }
        stocks.setThreshold(warehouseId(), variantId, threshold);
    }

    // Why: always in the order of the variants, so two orders cannot wait for each other.
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserve(String reference, Map<Long, Integer> quantities) {
        var warehouse = warehouseId();
        new TreeMap<>(quantities).forEach((variantId, quantity) -> {
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be positive");
            }
            if (stocks.reserve(warehouse, variantId, quantity) == 0) {
                throw notEnough(variantId);
            }
            reservations.save(new StockReservation(new ReservationId(reference, warehouse, variantId), quantity));
        });
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Map<Long, Integer> release(String reference) {
        var released = new TreeMap<Long, Integer>();
        for (var held : reservations.lockByReference(reference)) {
            var id = held.getId();
            if (stocks.release(id.warehouseId(), id.variantId(), held.getQuantity()) == 0) {
                throw new IllegalStateException("Reserved stock does not match " + reference);
            }
            reservations.delete(held);
            released.put(id.variantId(), held.getQuantity());
        }
        return released;
    }

    long warehouseId() {
        return warehouses.findFirstByOrderByIdAsc().orElseThrow().getId();
    }

    InventoryException notEnough(long variantId) {
        var variant = catalog.describe(List.of(variantId)).get(variantId);
        if (variant == null) {
            return InventoryException.notFound("biến thể này");
        }
        return InventoryException.notEnough(variant.name(), available(List.of(variantId)).get(variantId));
    }

    Map<Long, Integer> onHand(Collection<Long> variantIds) {
        var known = byVariant(variantIds);
        return variantIds.stream().distinct().collect(Collectors.toMap(Function.identity(),
                id -> known.containsKey(id) ? known.get(id).onHand() : 0));
    }

    private Map<Long, StockLevel> byVariant(Collection<Long> variantIds) {
        return stocks.levels(warehouseId(), variantIds).stream()
                .collect(Collectors.toMap(StockLevel::variantId, Function.identity()));
    }

    private static StockResponse toResponse(VariantInfo variant, StockLevel stock) {
        var onHand = stock == null ? 0 : stock.onHand();
        var reserved = stock == null ? 0 : stock.reserved();
        var threshold = stock == null ? 0 : stock.lowThreshold();
        return new StockResponse(variant.id(), variant.sku(), variant.name(), variant.warrantyMonths(), onHand,
                reserved, onHand - reserved, threshold, stock != null && onHand - reserved <= threshold);
    }
}
