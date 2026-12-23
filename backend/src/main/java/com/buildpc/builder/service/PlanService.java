package com.buildpc.builder.service;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.buildpc.builder.dto.BuildCheck;
import com.buildpc.builder.dto.BuildItem;
import com.buildpc.builder.dto.BuildPlan;
import com.buildpc.builder.dto.BuildPlans;
import com.buildpc.builder.dto.PlanStyle;
import com.buildpc.builder.dto.Purpose;
import com.buildpc.builder.dto.Slot;
import com.buildpc.builder.rule.BuildPlanner;
import com.buildpc.builder.rule.Candidate;
import com.buildpc.builder.rule.Taste;
import com.buildpc.inventory.service.StockService;
import com.buildpc.product.dto.VariantPart;
import com.buildpc.product.service.VariantCatalog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlanService {

    private static final int SAVING_PERCENT = 80;
    private static final int MOST_KITS = 2;

    private final BuildPlanner planner;
    private final BuilderService builder;
    private final VariantCatalog catalog;
    private final StockService stocks;

    private record Wanted(PlanStyle style, Taste taste, long budget) {
    }

    @Transactional(readOnly = true)
    public BuildPlans plan(Purpose purpose, long budget, int ramGb, int storageGb) {
        var market = market(ramGb, storageGb);
        var taste = Taste.of(purpose);
        var seen = new HashSet<List<BuildItem>>();
        var plans = Stream.of(new Wanted(PlanStyle.BALANCED, taste, budget),
                        new Wanted(PlanStyle.FOCUSED, taste.focused(), budget),
                        new Wanted(PlanStyle.SAVING, taste, budget * SAVING_PERCENT / 100))
                .flatMap(wanted -> planner.best(market, wanted.taste(), wanted.budget()).map(PlanService::items)
                        .filter(seen::add).map(builder::check).filter(check -> isSafe(check, wanted.budget()))
                        .map(check -> new BuildPlan(wanted.style(), taste.focus(), check)).stream())
                .toList();
        return new BuildPlans(plans,
                plans.isEmpty() ? planner.cheapest(market).map(BuildPlanner::cost).orElse(null) : null);
    }

    private Map<Slot, List<Candidate>> market(int ramGb, int storageGb) {
        var market = new EnumMap<Slot, List<Candidate>>(Slot.class);
        for (var slot : Slot.values()) {
            var parts = catalog.partsIn(slot.name()).stream().filter(part -> part.offer().onSale()).toList();
            var available = stocks.available(parts.stream().map(part -> part.offer().variantId()).toList());
            market.put(slot, parts.stream().flatMap(part -> candidates(slot, part, available.get(part.offer().variantId())))
                    .filter(candidate -> isWanted(slot, candidate, ramGb, storageGb))
                    .sorted(Comparator.comparingLong(Candidate::cost).thenComparing(each -> each.part().variantId()))
                    .toList());
        }
        return market;
    }

    private static Stream<Candidate> candidates(Slot slot, VariantPart part, int available) {
        return IntStream.rangeClosed(1, Math.min(available, slot == Slot.RAM ? MOST_KITS : 1)).mapToObj(quantity ->
                new Candidate(BuilderService.toPart(part, quantity, available),
                        part.offer().priceFor(quantity) * quantity));
    }

    private static boolean isWanted(Slot slot, Candidate candidate, int ramGb, int storageGb) {
        return switch (slot) {
            case RAM -> candidate.part().totalGigabytes() >= ramGb;
            case STORAGE -> candidate.part().totalGigabytes() >= storageGb && !candidate.part().isHardDisk();
            default -> true;
        };
    }

    private static boolean isSafe(BuildCheck check, long budget) {
        return check.purchasable() && check.results().isEmpty() && check.total() <= budget;
    }

    private static List<BuildItem> items(Map<Slot, Candidate> build) {
        return build.entrySet().stream().map(each -> new BuildItem(each.getKey(), each.getValue().part().variantId(),
                each.getValue().part().quantity())).toList();
    }
}
