package com.buildpc.inventory.service;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.common.web.PageResponse;
import com.buildpc.inventory.dto.StockAge;
import com.buildpc.inventory.dto.StockResponse;
import com.buildpc.inventory.dto.WarehouseQuantity;
import com.buildpc.inventory.dto.WarehouseStock;
import com.buildpc.inventory.entity.ReservationId;
import com.buildpc.inventory.entity.StockReservation;
import com.buildpc.inventory.repository.BundleStore;
import com.buildpc.inventory.repository.StockAges;
import com.buildpc.inventory.repository.StockLevel;
import com.buildpc.inventory.repository.StockRepository;
import com.buildpc.inventory.repository.StockReservationRepository;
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
    private final WarehouseService warehouses;
    private final BundleStore bundles;
    private final VariantCatalog catalog;
    private final StockAges ages;

    @Transactional(readOnly = true)
    public PageResponse<StockResponse> search(String text, boolean onlyLow, Long warehouseId, int page, int size) {
        var names = warehouses.names();
        var found = catalog.search(text, wanted(onlyLow, warehouseId), page, size);
        var ids = found.items().stream().map(VariantInfo::id).toList();
        var known = byVariant(ids);
        var kits = bundles.of(ids).keySet();
        var available = available(ids);
        var items = found.items().stream().map(variant -> kits.contains(variant.id())
                ? toKit(variant, available.get(variant.id())) : toResponse(variant, known.getOrDefault(variant.id(), List.of()), names)).toList();
        return new PageResponse<>(items, page, size, found.total());
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> available(Collection<Long> variantIds) {
        var kits = bundles.of(variantIds);
        var known = byVariant(Stream.concat(variantIds.stream(),
                kits.values().stream().flatMap(parts -> parts.keySet().stream())).collect(Collectors.toSet()));
        ToIntFunction<Long> own = id -> known.getOrDefault(id, List.of()).stream().mapToInt(StockLevel::available).sum();
        return variantIds.stream().distinct().collect(Collectors.toMap(Function.identity(), id -> kits.containsKey(id)
                ? kits.get(id).entrySet().stream().mapToInt(part -> own.applyAsInt(part.getKey()) / part.getValue())
                        .min().orElse(0)
                : own.applyAsInt(id)));
    }

    @Transactional(readOnly = true)
    public List<StockAge> notMovedSince(Instant since, int limit) {
        return ages.notMovedSince(since, limit);
    }

    @Transactional
    public void setThreshold(long variantId, int threshold) {
        if (catalog.describe(List.of(variantId)).isEmpty()) {
            throw InventoryException.notFound("biến thể này");
        }
        stocks.setThreshold(warehouses.mainId(), variantId, threshold);
    }

    // Why: always in the order of the variants, so two orders cannot wait for each other.
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserve(String reference, Map<Long, Integer> quantities) {
        bundles.open(reference, new TreeSet<>(quantities.keySet()));
        var parts = inParts(quantities);
        var first = warehouseFor(parts, warehouses.mainId());
        parts.forEach((variantId, quantity) -> {
            var taken = stocks.reserveAnywhere(first, variantId, quantity);
            if (taken.isEmpty()) {
                throw notEnough(variantId);
            }
            taken.forEach(held -> reservations.save(new StockReservation(
                    new ReservationId(reference, held.getWarehouseId(), variantId), held.getQuantity())));
        });
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Map<Long, Integer> release(String reference) {
        var released = new TreeMap<Long, Integer>();
        lockHeld(reference).forEach(held -> {
            letGo(held);
            released.merge(held.getId().variantId(), held.getQuantity(), Integer::sum);
        });
        return released;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void close(String reference) {
        bundles.close(reference);
    }

    List<StockReservation> lockHeld(String reference) {
        var held = reservations.lockByReference(reference);
        if (!held.isEmpty()) {
            stocks.lockRows(held.stream().map(line -> line.getId().variantId()).toList());
        }
        return held;
    }

    void letGo(StockReservation held) {
        var id = held.getId();
        if (stocks.release(id.warehouseId(), id.variantId(), held.getQuantity()) == 0) {
            throw new IllegalStateException("Reserved stock does not match " + id.reference());
        }
        reservations.delete(held);
    }

    void hold(ReservationId id, int quantity) {
        if (stocks.reserve(id.warehouseId(), id.variantId(), quantity) == 0) {
            throw notEnough(id.variantId(), id.warehouseId());
        }
        reservations.findById(id).ifPresentOrElse(held -> held.add(quantity),
                () -> reservations.save(new StockReservation(id, quantity)));
    }

    Map<Long, List<WarehouseQuantity>> held(String reference) {
        var names = warehouses.names();
        return reservations.findByIdReference(reference).stream()
                .sorted(Comparator.comparing(held -> held.getId().warehouseId()))
                .collect(Collectors.groupingBy(held -> held.getId().variantId(), Collectors.mapping(
                        held -> new WarehouseQuantity(held.getId().warehouseId(),
                                names.get(held.getId().warehouseId()), held.getQuantity()), Collectors.toList())));
    }

    long warehouseFor(Map<Long, Integer> quantities, long preferred) {
        var free = byVariant(quantities.keySet());
        return Stream.concat(Stream.of(preferred), warehouses.names().keySet().stream().sorted())
                .filter(warehouse -> quantities.entrySet().stream().allMatch(line ->
                        in(warehouse, free.get(line.getKey())).filter(stock ->
                                stock.available() >= line.getValue()).isPresent()))
                .findFirst().orElse(preferred);
    }

    private Map<Long, Integer> inParts(Map<Long, Integer> quantities) {
        var kits = bundles.hold(quantities.keySet());
        var needed = new TreeMap<Long, Integer>();
        quantities.forEach((variantId, quantity) -> {
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be positive");
            }
            kits.getOrDefault(variantId, Map.of(variantId, 1))
                    .forEach((part, each) -> needed.merge(part, each * quantity, Integer::sum));
        });
        return needed;
    }

    boolean hasBundle(Collection<Long> variantIds) {
        return !bundles.of(variantIds).isEmpty();
    }

    InventoryException notEnough(long variantId) {
        var variant = catalog.describe(List.of(variantId)).get(variantId);
        if (variant == null) {
            return InventoryException.notFound("biến thể này");
        }
        return InventoryException.notEnough(variant.name(), available(List.of(variantId)).get(variantId));
    }

    InventoryException notEnough(long variantId, long warehouseId) {
        var name = catalog.describe(List.of(variantId)).get(variantId).name();
        return InventoryException.notEnough(name + " ở " + warehouses.name(warehouseId),
                in(warehouseId, byVariant(List.of(variantId)).get(variantId)).map(StockLevel::available).orElse(0));
    }

    boolean hasAny(long variantId) {
        return stocks.levels(List.of(variantId)).stream().anyMatch(level -> level.onHand() > 0);
    }

    Map<Long, Integer> onHand(long warehouseId, Collection<Long> variantIds) {
        var known = byVariant(variantIds);
        return variantIds.stream().distinct().collect(Collectors.toMap(Function.identity(),
                id -> in(warehouseId, known.get(id)).map(StockLevel::onHand).orElse(0)));
    }

    Map<Long, Integer> available(long warehouseId, Collection<Long> variantIds) {
        var known = byVariant(variantIds);
        return variantIds.stream().distinct().collect(Collectors.toMap(Function.identity(),
                id -> in(warehouseId, known.get(id)).map(StockLevel::available).orElse(0)));
    }

    private Set<Long> wanted(boolean onlyLow, Long warehouseId) {
        if (!onlyLow && warehouseId == null) {
            return null;
        }
        var ids = new HashSet<>(onlyLow ? stocks.findLowVariantIds() : stocks.findVariantIdsIn(warehouseId));
        if (onlyLow && warehouseId != null) {
            ids.retainAll(Set.copyOf(stocks.findVariantIdsIn(warehouseId)));
        }
        return ids;
    }

    private Map<Long, List<StockLevel>> byVariant(Collection<Long> variantIds) {
        return stocks.levels(variantIds).stream().collect(Collectors.groupingBy(StockLevel::variantId));
    }

    private static Optional<StockLevel> in(long warehouseId, List<StockLevel> levels) {
        return levels == null ? Optional.empty()
                : levels.stream().filter(level -> level.warehouseId() == warehouseId).findFirst();
    }

    private static StockResponse toResponse(VariantInfo variant, List<StockLevel> levels,
            Map<Long, String> names) {
        var onHand = levels.stream().mapToInt(StockLevel::onHand).sum();
        var reserved = levels.stream().mapToInt(StockLevel::reserved).sum();
        var threshold = levels.stream().mapToInt(StockLevel::lowThreshold).sum();
        return new StockResponse(variant.id(), variant.sku(), variant.name(), variant.warrantyMonths(), onHand,
                reserved, onHand - reserved, threshold, !levels.isEmpty() && onHand - reserved <= threshold, false,
                levels.stream().map(level -> new WarehouseStock(level.warehouseId(), names.get(level.warehouseId()),
                        level.onHand(), level.reserved(), level.available())).toList());
    }

    private static StockResponse toKit(VariantInfo variant, int available) {
        return new StockResponse(variant.id(), variant.sku(), variant.name(), variant.warrantyMonths(), available,
                0, available, 0, false, true, List.of());
    }
}
