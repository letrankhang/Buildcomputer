package com.buildpc.shop.service;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.inventory.service.StockService;
import com.buildpc.product.dto.VariantInfo;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.shop.dto.Availability;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final StockService stocks;
    private final VariantCatalog variants;

    @Transactional(readOnly = true)
    public Map<Long, Availability> of(Collection<Long> variantIds) {
        var available = stocks.available(variantIds);
        return variants.describe(variantIds).values().stream().collect(Collectors.toMap(VariantInfo::id, variant ->
                available.get(variant.id()) > 0 ? Availability.IN_STOCK
                        : variant.comingSoon() ? Availability.COMING_SOON : Availability.OUT_OF_STOCK));
    }

    static Availability best(Collection<Availability> all) {
        return Stream.of(Availability.IN_STOCK, Availability.COMING_SOON).filter(all::contains).findFirst()
                .orElse(Availability.OUT_OF_STOCK);
    }
}
