package com.buildpc.builder.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.builder.dto.BuildLine;
import com.buildpc.builder.dto.BundleResponse;
import com.buildpc.builder.dto.RuleFinding;
import com.buildpc.builder.dto.RuleLevel;
import com.buildpc.inventory.service.BundleService;
import com.buildpc.inventory.service.StockService;
import com.buildpc.product.service.VariantCatalog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BundleAdminService {

    private final BundleService bundles;
    private final TemplateService templates;
    private final StockService stocks;
    private final VariantCatalog catalog;

    @Transactional(readOnly = true)
    public List<BundleResponse> all() {
        var all = bundles.all();
        var available = stocks.available(all.keySet());
        var names = catalog.describe(all.entrySet().stream().flatMap(bundle ->
                Stream.concat(Stream.of(bundle.getKey()), bundle.getValue().keySet().stream())).toList());
        return all.entrySet().stream().map(bundle -> {
            var computer = names.get(bundle.getKey());
            return new BundleResponse(computer.id(), computer.sku(), computer.name(), available.get(computer.id()),
                    bundle.getValue().entrySet().stream().sorted(Map.Entry.comparingByKey()).map(part ->
                            new BundleResponse.Component(names.get(part.getKey()).sku(),
                                    names.get(part.getKey()).name(), part.getValue())).toList());
        }).sorted(Comparator.comparing(BundleResponse::sku)).toList();
    }

    // Why: a rule that lacks data is not passed, and nobody checks a ready computer again before buying it.
    @Transactional
    public void define(long templateId, String sku) {
        var check = templates.get(templateId).check();
        var broken = check.results().stream().filter(result -> !BuilderService.STOCK_RULE.equals(result.rule()))
                .filter(result -> result.level() != RuleLevel.WARNING).findFirst();
        if (!check.missingSlots().isEmpty() || broken.isPresent()) {
            throw BuilderException.conflict("BUILD_NOT_READY", broken.map(RuleFinding::message)
                    .orElse("Cấu hình mẫu còn thiếu linh kiện bắt buộc"));
        }
        var computer = catalog.bySku(sku.strip()).orElseThrow(() ->
                BuilderException.conflict("SKU_UNKNOWN", "Không có sản phẩm nào mang mã SKU này"));
        if (catalog.parts(List.of(computer.id())).get(computer.id()).builderSlot() != null) {
            throw BuilderException.conflict("NOT_A_COMPUTER", "Mã SKU này là linh kiện, không phải PC bộ");
        }
        bundles.define(computer.id(), check.items().stream()
                .collect(Collectors.toMap(BuildLine::variantId, BuildLine::quantity)));
    }

    @Transactional
    public void dissolve(long variantId) {
        bundles.dissolve(variantId);
    }
}
