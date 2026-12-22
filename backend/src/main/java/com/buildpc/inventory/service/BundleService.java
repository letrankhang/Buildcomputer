package com.buildpc.inventory.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.buildpc.common.pages.PageRefresh;
import com.buildpc.inventory.repository.BundleStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BundleService {

    private final BundleStore bundles;
    private final StockService stocks;
    private final PageRefresh pages;

    @Transactional(readOnly = true)
    public Map<Long, Map<Long, Integer>> all() {
        return bundles.all();
    }

    @Transactional(readOnly = true)
    public Map<Long, Map<Long, Integer>> of(Collection<Long> variantIds) {
        return bundles.of(variantIds);
    }

    @Transactional
    public void define(long variantId, Map<Long, Integer> components) {
        requireNoOpenOrder(variantId);
        if (stocks.onHand(List.of(variantId)).get(variantId) > 0) {
            throw InventoryException.conflict("BUNDLE_HAS_STOCK",
                    "Mẫu PC này còn tồn riêng. Hãy xuất hết trước khi chuyển sang ghép từ linh kiện");
        }
        if (bundles.isComponent(variantId) || !bundles.of(components.keySet()).isEmpty()) {
            throw InventoryException.conflict("BUNDLE_NESTED", "PC bộ không được là linh kiện của một PC bộ khác");
        }
        bundles.replace(variantId, components);
        pages.afterCommit();
    }

    @Transactional
    public void dissolve(long variantId) {
        requireNoOpenOrder(variantId);
        bundles.delete(variantId);
        pages.afterCommit();
    }

    private void requireNoOpenOrder(long variantId) {
        bundles.lock(variantId);
        if (bundles.isOpen(variantId)) {
            throw InventoryException.conflict("BUNDLE_IN_USE",
                    "Mẫu PC này còn đơn chưa hoàn tất nên chưa đổi được cách quản lý tồn");
        }
    }
}
