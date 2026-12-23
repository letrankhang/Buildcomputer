package com.buildpc.builder.rule;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Random;
import java.util.stream.IntStream;

import com.buildpc.builder.dto.Purpose;
import com.buildpc.builder.dto.RuleLevel;
import com.buildpc.builder.dto.Slot;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class BuildPlannerTest {

    private static final int CHOICES = 3;
    private static final List<CompatibilityRule> RULES = rules();

    private final BuildPlanner planner = new BuildPlanner(RULES);

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12})
    void the_cheapest_build_is_the_one_found_by_trying_everything(long seed) {
        var market = market(new Random(seed));
        var expected = cheapestByTryingEverything(market);
        var found = planner.cheapest(market);
        assertThat(found.isPresent()).isEqualTo(expected.isPresent());
        found.ifPresent(build -> assertThat(BuildPlanner.cost(build)).isEqualTo(expected.getAsLong()));
    }

    @ParameterizedTest
    @EnumSource(Purpose.class)
    void every_plan_is_compatible_and_within_the_budget(Purpose purpose) {
        for (var seed = 1; seed <= 40; seed++) {
            var market = market(new Random(seed));
            var lowest = cheapestByTryingEverything(market);
            for (var percent : List.of(99, 100, 130, 200)) {
                var budget = lowest.orElse(20_000_000) * percent / 100;
                var plan = planner.best(market, Taste.of(purpose), budget);
                assertThat(plan.isPresent()).as("seed %d, %d%%", seed, percent)
                        .isEqualTo(lowest.isPresent() && percent >= 100);
                plan.ifPresent(build -> {
                    assertThat(BuildPlanner.cost(build)).isLessThanOrEqualTo(budget);
                    assertThat(isComplete(build)).isTrue();
                });
            }
        }
    }

    private static OptionalLong cheapestByTryingEverything(Map<Slot, List<Candidate>> market) {
        var builds = List.<Map<Slot, Candidate>>of(new EnumMap<>(Slot.class));
        for (var slot : Slot.values()) {
            var longer = new ArrayList<Map<Slot, Candidate>>();
            for (var build : builds) {
                longer.add(build);
                for (var candidate : market.get(slot)) {
                    var next = new EnumMap<Slot, Candidate>(Slot.class);
                    next.putAll(build);
                    next.put(slot, candidate);
                    longer.add(next);
                }
            }
            builds = slot.isAlwaysRequired() ? longer.stream().filter(build -> build.containsKey(slot)).toList() : longer;
        }
        return builds.stream().filter(BuildPlannerTest::isComplete).mapToLong(BuildPlanner::cost).min();
    }

    private static boolean isComplete(Map<Slot, Candidate> build) {
        var parts = new EnumMap<Slot, List<Part>>(Slot.class);
        build.forEach((slot, candidate) -> parts.put(slot, List.of(candidate.part())));
        var pc = new PcBuild(parts);
        return pc.missing().isEmpty() && RULES.stream().map(rule -> rule.check(pc).level())
                .allMatch(level -> level == RuleLevel.PASS || level == RuleLevel.SKIPPED);
    }

    private static Map<Slot, List<Candidate>> market(Random random) {
        var market = new EnumMap<Slot, List<Candidate>>(Slot.class);
        for (var slot : Slot.values()) {
            market.put(slot, IntStream.range(0, CHOICES).mapToObj(index -> {
                var part = new Part(slot.ordinal() * 10L + index, slot.name() + index, 1, 5, true, specs(slot, random));
                return new Candidate(part, (5 + random.nextInt(60)) * 100_000L);
            }).sorted((a, b) -> Long.compare(a.cost(), b.cost())).toList());
        }
        return market;
    }

    private static Map<String, Object> specs(Slot slot, Random random) {
        var isAmd = random.nextInt(3) > 0;
        var socket = isAmd ? "AM5" : "LGA1700";
        var series = isAmd ? "Ryzen 7000" : "Core 14";
        return switch (slot) {
            case CPU -> Map.of("socket", socket, "cpu_series", series, "tdp_w", 65 + random.nextInt(100), "has_igpu",
                    random.nextBoolean(), "includes_cooler", random.nextBoolean());
            case MAINBOARD -> Map.of("socket", socket, "supported_cpu_series", List.of(series), "ddr",
                    isAmd || random.nextBoolean() ? "DDR5" : "DDR4", "ram_slots", 2, "max_ram_gb", 96, "board_size",
                    random.nextBoolean() ? "ATX" : "Micro-ATX", "m2_nvme_slots", 1, "m2_sata_slots", 0, "sata_ports", 4,
                    "pcie_x16_slots", 1);
            case RAM -> Map.of("ddr", random.nextInt(4) > 0 ? "DDR5" : "DDR4", "form", "PC", "modules",
                    1 + random.nextInt(2), "capacity_gb", 16 << random.nextInt(3));
            case GPU -> Map.of("length_mm", 200 + random.nextInt(140), "thickness_slots", 2, "tdp_w",
                    120 + random.nextInt(200), "recommended_psu_w", 550, "power_6pin", 0, "power_8pin",
                    random.nextInt(3), "power_16pin", 0);
            case STORAGE -> Map.of("interface", random.nextBoolean() ? "M.2 NVMe" : "SATA", "capacity_gb",
                    500 << random.nextInt(3));
            case PSU -> Map.of("power_w", 450 + 100 * random.nextInt(5), "psu_size", "ATX", "power_6pin", 0,
                    "power_8pin", random.nextInt(4), "power_16pin", 0);
            case CASE -> Map.of("supported_board_sizes", random.nextInt(3) > 0 ? List.of("ATX", "Micro-ATX")
                    : List.of("Micro-ATX"), "max_gpu_length_mm", 300 + random.nextInt(80), "max_gpu_slots", 3,
                    "max_cooler_height_mm", 165, "has_radiator_mount", false, "supported_psu_sizes", List.of("ATX"));
            case COOLER -> Map.of("kind", "Khí", "supported_sockets", List.of("AM5", "LGA1700"), "height_mm",
                    150 + random.nextInt(20), "max_tdp_w", 120 + random.nextInt(100));
        };
    }

    private static List<CompatibilityRule> rules() {
        try (var context = new AnnotationConfigApplicationContext(CompatibilityRule.class.getPackageName())) {
            return List.copyOf(context.getBeansOfType(CompatibilityRule.class).values());
        }
    }
}
