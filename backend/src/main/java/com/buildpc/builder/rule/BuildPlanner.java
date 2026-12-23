package com.buildpc.builder.rule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import com.buildpc.builder.dto.RuleLevel;
import com.buildpc.builder.dto.Slot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BuildPlanner {

    // Why: later parts are checked against earlier ones, so the parts that rule out most come first.
    private static final List<Slot> ORDER = List.of(Slot.CPU, Slot.MAINBOARD, Slot.RAM, Slot.GPU, Slot.CASE, Slot.PSU,
            Slot.COOLER, Slot.STORAGE);
    private static final int PAIRS = 40;
    private static final int MAX_STEPS = 100_000;

    private final List<CompatibilityRule> rules;

    public Optional<Map<Slot, Candidate>> cheapest(Map<Slot, List<Candidate>> market) {
        return new Search(market, Long.MAX_VALUE).complete(new EnumMap<>(Slot.class));
    }

    public Optional<Map<Slot, Candidate>> best(Map<Slot, List<Candidate>> market, Taste taste, long budget) {
        var cheapest = cheapest(market).filter(found -> cost(found) <= budget);
        if (cheapest.isEmpty()) {
            return cheapest;
        }
        var found = new ArrayList<>(List.of(improve(cheapest.get(), market, taste, budget)));
        var search = new Search(market, budget);
        for (var pair : pairs(market, taste, budget)) {
            var completed = memoryKinds(market).stream().map(ddr -> search.onBoards(ddr).complete(pair))
                    .flatMap(Optional::stream).map(build -> improve(build, market, taste, budget)).toList();
            found.addAll(completed);
            if (found.size() > PAIRS) {
                break;
            }
        }
        return found.stream().max(Comparator.comparingDouble(build -> worth(build, taste)));
    }

    public static long cost(Map<Slot, Candidate> build) {
        return build.values().stream().mapToLong(Candidate::cost).sum();
    }

    private List<Map<Slot, Candidate>> pairs(Map<Slot, List<Candidate>> market, Taste taste, long budget) {
        return market.get(Slot.CPU).stream().flatMap(cpu -> {
            var alone = Map.of(Slot.CPU, cpu);
            var withCard = market.get(Slot.GPU).stream().map(gpu -> Map.of(Slot.CPU, cpu, Slot.GPU, gpu));
            return cpu.part().is("has_igpu") ? Stream.concat(Stream.of(alone), withCard) : withCard;
        }).filter(pair -> cost(pair) < budget).sorted(Comparator.comparingDouble((Map<Slot, Candidate> pair) ->
                taste.worth(Slot.CPU, pair.get(Slot.CPU)) + taste.worth(Slot.GPU, pair.get(Slot.GPU))
                        + taste.worthOfRest(budget - cost(pair))).reversed()).toList();
    }

    private static List<String> memoryKinds(Map<Slot, List<Candidate>> market) {
        return market.get(Slot.MAINBOARD).stream().map(board -> board.part().text("ddr")).distinct().sorted().toList();
    }

    private Map<Slot, Candidate> improve(Map<Slot, Candidate> start, Map<Slot, List<Candidate>> market, Taste taste,
            long budget) {
        var build = new EnumMap<>(start);
        while (true) {
            var left = budget - cost(build);
            Slot slotToChange = null;
            Candidate change = null;
            var bestRate = 0.0;
            for (var slot : ORDER) {
                var current = build.get(slot);
                if (current == null || slot == Slot.CPU || slot == Slot.GPU) {
                    continue;
                }
                for (var other : market.get(slot)) {
                    var gain = taste.worth(slot, other) - taste.worth(slot, current);
                    var extra = other.cost() - current.cost();
                    var rate = gain / Math.max(extra, 1);
                    if (rate > bestRate && extra <= left && fits(build, slot, other)) {
                        slotToChange = slot;
                        change = other;
                        bestRate = rate;
                    }
                }
            }
            if (change == null) {
                return build;
            }
            build.put(slotToChange, change);
        }
    }

    private boolean fits(Map<Slot, Candidate> build, Slot slot, Candidate candidate) {
        var changed = new EnumMap<Slot, Candidate>(Slot.class);
        changed.putAll(build);
        changed.put(slot, candidate);
        var parts = toBuild(changed);
        return rules.stream().filter(rule -> rule.comparesParts() && rule.slots().contains(slot))
                .map(rule -> rule.check(parts).level())
                .allMatch(level -> level == RuleLevel.PASS || level == RuleLevel.SKIPPED);
    }

    private static double worth(Map<Slot, Candidate> build, Taste taste) {
        var parts = build.entrySet().stream().filter(each -> each.getKey() != Slot.GPU && each.getKey() != Slot.COOLER)
                .mapToDouble(each -> taste.worth(each.getKey(), each.getValue())).sum();
        return parts + taste.worth(Slot.GPU, build.get(Slot.GPU));
    }

    private static PcBuild toBuild(Map<Slot, Candidate> chosen) {
        var parts = new EnumMap<Slot, List<Part>>(Slot.class);
        chosen.forEach((slot, candidate) -> parts.put(slot, List.of(candidate.part())));
        return new PcBuild(parts);
    }

    private final class Search {

        private final Map<Slot, List<Candidate>> market;
        private final long budget;
        private Map<Slot, Candidate> found;
        private long limit;
        private int steps;

        Search(Map<Slot, List<Candidate>> market, long budget) {
            this.market = market;
            this.budget = budget;
        }

        Search onBoards(String ddr) {
            var narrowed = new EnumMap<>(market);
            narrowed.put(Slot.MAINBOARD, market.get(Slot.MAINBOARD).stream()
                    .filter(board -> ddr.equals(board.part().text("ddr"))).toList());
            return new Search(narrowed, budget);
        }

        Optional<Map<Slot, Candidate>> complete(Map<Slot, Candidate> start) {
            limit = budget;
            var chosen = new EnumMap<Slot, Candidate>(Slot.class);
            chosen.putAll(start);
            if (start.isEmpty() || fits(start, Slot.CPU, start.get(Slot.CPU))) {
                choose(chosen, 0);
            }
            return Optional.ofNullable(found);
        }

        private void choose(EnumMap<Slot, Candidate> chosen, int position) {
            if (position == ORDER.size()) {
                found = new EnumMap<>(chosen);
                limit = cost(chosen) - 1;
                return;
            }
            var slot = ORDER.get(position);
            if (chosen.containsKey(slot) || !toBuild(chosen).missing().contains(slot)) {
                choose(chosen, position + 1);
                return;
            }
            var room = limit - cost(chosen) - lowestCostAfter(chosen, slot);
            for (var candidate : market.get(slot)) {
                if (candidate.cost() > room || ++steps > MAX_STEPS) {
                    return;
                }
                if (fits(chosen, slot, candidate)) {
                    chosen.put(slot, candidate);
                    choose(chosen, position + 1);
                    chosen.remove(slot);
                    room = limit - cost(chosen) - lowestCostAfter(chosen, slot);
                }
            }
        }

        private long lowestCostAfter(Map<Slot, Candidate> chosen, Slot slot) {
            return Stream.of(Slot.values()).filter(each -> each.isAlwaysRequired() && each != slot)
                    .filter(each -> !chosen.containsKey(each) && !market.get(each).isEmpty())
                    .mapToLong(each -> market.get(each).getFirst().cost()).sum();
        }
    }
}
