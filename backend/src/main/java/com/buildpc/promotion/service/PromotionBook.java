package com.buildpc.promotion.service;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.pages.PageRefresh;
import com.buildpc.common.security.Actor;
import com.buildpc.product.dto.VariantInfo;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.promotion.dto.Schedule;
import com.buildpc.promotion.repository.PromotionStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class PromotionBook {

    private final PromotionStore promotions;
    private final VariantCatalog catalog;
    private final AuditService audit;
    private final PageRefresh pages;
    private final Clock clock;

    long save(Actor actor, Long id, String kind, Schedule schedule, Map<String, Object> facts) {
        if (!schedule.startsAt().isBefore(schedule.endsAt())) {
            throw PromotionException.invalid("schedule.endsAt", "Thời gian kết thúc phải sau thời gian bắt đầu");
        }
        if (id != null && !promotions.change(id, kind, schedule)) {
            throw PromotionException.notFound();
        }
        var saved = id == null ? promotions.add(kind, schedule, clock.instant()) : id;
        var after = new HashMap<String, Object>(facts);
        after.putAll(Map.of("title", schedule.name().strip(), "startsAt", schedule.startsAt(), "endsAt",
                schedule.endsAt(), "active", schedule.active()));
        audit.record(actor, "PROMOTION_SAVED", new AuditTarget("PROMOTION", saved, schedule.name().strip()), null,
                after);
        pages.afterCommit();
        return saved;
    }

    VariantInfo variant(String field, String sku) {
        return catalog.bySku(sku.strip()).orElseThrow(() ->
                PromotionException.invalid(field, "Không có sản phẩm nào mang mã SKU " + sku.strip()));
    }
}
