package com.buildpc.builder.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.buildpc.builder.repository.BuildStore.Item;
import com.buildpc.builder.dto.BuildCheck;
import com.buildpc.builder.dto.BuildItem;
import com.buildpc.builder.dto.BuildLine;
import com.buildpc.builder.dto.PartOption;
import com.buildpc.builder.dto.RuleFinding;
import com.buildpc.builder.dto.RuleLevel;
import com.buildpc.builder.dto.Slot;
import com.buildpc.builder.rule.CompatibilityRule;
import com.buildpc.builder.rule.Part;
import com.buildpc.builder.rule.PcBuild;
import com.buildpc.builder.rule.PowerEstimate;
import com.buildpc.common.text.PlainText;
import com.buildpc.common.web.PageResponse;
import com.buildpc.inventory.service.StockService;
import com.buildpc.product.dto.VariantOffer;
import com.buildpc.product.dto.VariantPart;
import com.buildpc.product.service.VariantCatalog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BuilderService {

    static final String STOCK_RULE = "TT-16";

    private static final Comparator<PartOption> ORDER = Comparator.comparing(PartOption::inStock).reversed()
            .thenComparing(PartOption::price).thenComparing(PartOption::variantId);

    private final List<CompatibilityRule> rules;
    private final VariantCatalog catalog;
    private final StockService stocks;

    @Transactional(readOnly = true)
    public BuildCheck check(List<BuildItem> items) {
        var found = catalog.parts(items.stream().map(BuildItem::variantId).toList());
        var build = build(items, found);
        var results = findings(build, rules.stream());
        var missing = build.missing();
        var power = PowerEstimate.of(build);
        var available = stocks.available(found.keySet());
        var lines = items.stream().sorted(Comparator.comparing(BuildItem::slot)).map(item ->
                toLine(item, found.get(item.variantId()).offer(), available.get(item.variantId()))).toList();
        var purchasable = missing.isEmpty() && results.stream().allMatch(each -> each.level() == RuleLevel.WARNING);
        return new BuildCheck(purchasable, lines.stream().mapToLong(line -> line.price() * line.quantity()).sum(),
                power.estimated(), power.recommended(), missing, results, lines);
    }

    // Why: a saved part may have moved to another category since, and must not break the whole build.
    BuildCheck recheck(List<Item> items) {
        var found = catalog.parts(items.stream().map(Item::variantId).toList());
        return check(items.stream().filter(item -> item.slot().name().equals(found.get(item.variantId()).builderSlot()))
                .map(item -> new BuildItem(item.slot(), item.variantId(), item.quantity())).toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<PartOption> options(Slot slot, List<BuildItem> selected, String text, boolean everything,
            int page, int size) {
        var build = build(selected, catalog.parts(selected.stream().map(BuildItem::variantId).toList()));
        var words = PlainText.fold(text).split("\\s+");
        var candidates = catalog.partsIn(slot.name()).stream().filter(part -> part.offer().onSale())
                .filter(part -> Stream.of(words).allMatch(searchable(part)::contains)).toList();
        var available = stocks.available(candidates.stream().map(part -> part.offer().variantId()).toList());
        var options = candidates.stream()
                .map(part -> toOption(slot, build, part, available.get(part.offer().variantId())))
                .filter(option -> everything || option.fits()).sorted(ORDER).toList();
        return new PageResponse<>(options.stream().skip((long) page * size).limit(size).toList(), page, size,
                (long) options.size());
    }

    private PartOption toOption(Slot slot, PcBuild build, VariantPart candidate, int available) {
        var offer = candidate.offer();
        var results = findings(build.with(slot, toPart(candidate, 1, available)),
                rules.stream().filter(rule -> rule.comparesParts() && rule.slots().contains(slot)));
        return new PartOption(offer.variantId(), offer.name(), offer.slug(), offer.imageUrl(), offer.price(),
                offer.listPrice(), available > 0, results.stream().noneMatch(each -> each.level() == RuleLevel.ERROR),
                results);
    }

    private PcBuild build(List<BuildItem> items, Map<Long, VariantPart> found) {
        if (items.stream().map(BuildItem::variantId).distinct().count() < items.size()) {
            throw BuilderException.invalid("Một linh kiện bị chọn hai lần");
        }
        var available = stocks.available(found.keySet());
        var build = new PcBuild(Map.of());
        for (var item : items) {
            var part = found.get(item.variantId());
            if (part == null || !item.slot().name().equals(part.builderSlot())) {
                throw BuilderException.invalid("Cấu hình có linh kiện không tồn tại hoặc đặt sai vị trí");
            }
            if (!item.slot().isRepeatable() && (item.quantity() > 1 || !build.lacks(item.slot()))) {
                throw BuilderException.invalid("Chỉ chọn được một " + item.slot().getLabel());
            }
            build = build.with(item.slot(), toPart(part, item.quantity(), available.get(item.variantId())));
        }
        return build;
    }

    private static List<RuleFinding> findings(PcBuild build, Stream<CompatibilityRule> rules) {
        return rules.sorted(Comparator.comparing(CompatibilityRule::code)).flatMap(rule -> {
            var result = rule.check(build);
            return result.level() == RuleLevel.PASS || result.level() == RuleLevel.SKIPPED ? Stream.empty()
                    : Stream.of(new RuleFinding(rule.code(), result.level(), rule.slots(), result.message()));
        }).toList();
    }

    private static String searchable(VariantPart part) {
        return PlainText.fold(part.offer().name() + " " + part.offer().sku());
    }

    private static Part toPart(VariantPart part, int quantity, int available) {
        var offer = part.offer();
        return new Part(offer.variantId(), offer.name(), quantity, available, offer.onSale(), part.specs());
    }

    private static BuildLine toLine(BuildItem item, VariantOffer offer, int available) {
        return new BuildLine(item.slot(), item.variantId(), item.quantity(), offer.name(), offer.slug(),
                offer.imageUrl(), offer.priceFor(item.quantity()), offer.listPrice(),
                offer.onSale() && available >= item.quantity());
    }
}
