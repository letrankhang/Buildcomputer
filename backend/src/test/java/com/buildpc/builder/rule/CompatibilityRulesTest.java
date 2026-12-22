package com.buildpc.builder.rule;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.buildpc.builder.dto.RuleLevel;
import com.buildpc.builder.dto.Slot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class CompatibilityRulesTest {

    private static final Map<String, CompatibilityRule> RULES = rules();

    private final Map<Slot, Map<String, Object>> specs = goodBuild();
    private int quantity = 1;
    private int available = 10;

    @Test
    void a_good_build_passes_all_sixteen_rules() {
        assertThat(RULES).hasSize(16);
        assertThat(RULES.values()).allSatisfy(rule -> assertThat(rule.check(build()).level()).as(rule.code())
                .isEqualTo(RuleLevel.PASS));
        assertThat(build().missing()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "TT-01 | CPU | socket=LGA1851 | ERROR | CPU dùng socket LGA1851, Mainboard dùng AM5",
            "TT-02 | CPU | cpu_series=Ryzen 3000 | ERROR | Mainboard không hỗ trợ CPU Ryzen 3000",
            "TT-02 | CPU | cpu_series=Ryzen 9000 | WARNING | Mainboard cần BIOS bản F20 trở lên để chạy CPU Ryzen 9000",
            "TT-03 | RAM | ddr=DDR4 | ERROR | RAM là DDR4, Mainboard dùng DDR5",
            "TT-03 | RAM | form=Laptop | ERROR | RAM là RAM dành cho Laptop",
            "TT-04 | RAM | modules=5 | ERROR | Có 5 thanh RAM, Mainboard chỉ có 4 khe",
            "TT-04 | RAM | capacity_gb=256 | ERROR | Tổng 256GB RAM, Mainboard nhận tối đa 192GB",
            "TT-05 | COOLER | supported_sockets=[LGA1700] | ERROR | Tản nhiệt không có ngàm cho socket AM5",
            "TT-06 | COOLER | max_tdp_w=100 | WARNING | Tản nhiệt chịu được 100W, CPU tiêu thụ 125W",
            "TT-07 | COOLER | height_mm=170 | ERROR | Tản nhiệt cao 170mm, vỏ máy nhận tối đa 165mm",
            "TT-07 | COOLER | kind=Nước;radiator=420mm | ERROR | Vỏ máy không lắp được két nước 420mm",
            "TT-08 | MAINBOARD | board_size=E-ATX | ERROR | Vỏ máy không lắp được Mainboard cỡ E-ATX",
            "TT-09 | GPU | length_mm=331 | ERROR | Card đồ họa dài 331mm, vỏ máy nhận tối đa 330mm",
            "TT-09 | GPU | thickness_slots=3.5 | ERROR | Card đồ họa dày 3,5 khe, vỏ máy nhận tối đa 3 khe",
            "TT-09 | GPU | length_mm=321 | WARNING | Card đồ họa chỉ dư dưới 10mm chiều dài trong vỏ máy",
            "TT-10 | MAINBOARD | m2_nvme_slots=0 | ERROR | Có 1 ổ M.2 NVMe, Mainboard chỉ nhận 0",
            "TT-11 | MAINBOARD | pcie_x16_slots=0 | ERROR | Mainboard không có khe PCIe x16 cho card đồ họa",
            "TT-12 | PSU | power_8pin=1 | ERROR | Nguồn không đủ đầu cấp cho card đồ họa, card cần: 2 đầu 8 chân",
            "TT-13 | PSU | psu_size=SFX | ERROR | Vỏ máy không lắp được nguồn cỡ SFX",
            "TT-14 | PSU | power_w=400 | ERROR | Nguồn 400W thấp hơn mức tiêu thụ ước tính 405W",
            "TT-14 | PSU | power_w=500 | WARNING | Nguồn 500W thấp hơn mức khuyến nghị 550W"})
    void a_part_that_does_not_match_is_named(String code, Slot slot, String changes, RuleLevel level, String message) {
        for (var change : changes.split(";")) {
            var parts = change.split("=");
            specs.get(slot).put(parts[0], value(parts[1]));
        }
        assertThat(check(code)).isEqualTo(new RuleResult(level, message));
    }

    @ParameterizedTest
    @CsvSource({"TT-01,CPU,socket", "TT-01,MAINBOARD,socket", "TT-02,CPU,cpu_series",
            "TT-02,MAINBOARD,supported_cpu_series", "TT-03,RAM,ddr", "TT-03,RAM,form", "TT-03,MAINBOARD,ddr",
            "TT-04,RAM,modules", "TT-04,RAM,capacity_gb", "TT-04,MAINBOARD,ram_slots", "TT-04,MAINBOARD,max_ram_gb",
            "TT-05,COOLER,supported_sockets", "TT-05,CPU,socket", "TT-06,COOLER,max_tdp_w", "TT-06,CPU,tdp_w",
            "TT-07,COOLER,kind", "TT-07,COOLER,height_mm", "TT-07,CASE,max_cooler_height_mm",
            "TT-08,MAINBOARD,board_size", "TT-08,CASE,supported_board_sizes", "TT-09,GPU,length_mm",
            "TT-09,GPU,thickness_slots", "TT-09,CASE,max_gpu_length_mm", "TT-09,CASE,max_gpu_slots",
            "TT-10,STORAGE,interface", "TT-10,MAINBOARD,m2_nvme_slots", "TT-10,MAINBOARD,sata_ports",
            "TT-11,MAINBOARD,pcie_x16_slots", "TT-12,GPU,power_16pin", "TT-12,PSU,power_8pin", "TT-13,PSU,psu_size",
            "TT-13,CASE,supported_psu_sizes", "TT-14,PSU,power_w", "TT-14,CPU,tdp_w", "TT-14,GPU,recommended_psu_w",
            "TT-15,CPU,has_igpu"})
    void a_missing_value_is_never_taken_for_a_match(String code, Slot slot, String spec) {
        specs.get(slot).remove(spec);
        assertThat(check(code)).isEqualTo(new RuleResult(RuleLevel.UNKNOWN,
                slot.getLabel() + ": chưa đủ dữ liệu, cần nhân viên xác nhận"));
    }

    @ParameterizedTest
    @CsvSource({"TT-01,CPU", "TT-05,COOLER", "TT-09,GPU", "TT-10,STORAGE", "TT-14,PSU", "TT-15,CPU"})
    void a_rule_waits_until_its_parts_are_chosen(String code, Slot slot) {
        specs.remove(slot);
        assertThat(check(code).level()).isEqualTo(RuleLevel.SKIPPED);
    }

    @Test
    void water_cooling_needs_a_case_that_says_which_sizes_it_takes() {
        specs.get(Slot.COOLER).putAll(Map.of("kind", "Nước", "radiator", "240mm"));
        assertThat(check("TT-07").level()).isEqualTo(RuleLevel.PASS);
        specs.get(Slot.CASE).remove("supported_radiators");
        assertThat(check("TT-07").level()).isEqualTo(RuleLevel.UNKNOWN);
        specs.get(Slot.CASE).put("supported_radiators", List.of("240mm"));
        specs.get(Slot.COOLER).remove("radiator");
        assertThat(check("TT-07").level()).isEqualTo(RuleLevel.UNKNOWN);
        specs.get(Slot.CASE).put("has_radiator_mount", false);
        assertThat(check("TT-07").message()).isEqualTo("Vỏ máy không lắp được két nước");
    }

    @Test
    void several_kits_and_drives_are_added_up() {
        quantity = 3;
        assertThat(check("TT-04").message()).isEqualTo("Có 6 thanh RAM, Mainboard chỉ có 4 khe");
        assertThat(check("TT-10").message()).isEqualTo("Có 3 ổ M.2 NVMe, Mainboard chỉ nhận 2");
    }

    @Test
    void drives_that_may_share_a_slot_need_a_look() {
        var sata = new Part(99, "Ổ", 1, 5, true, Map.of("interface", "M.2 SATA"));
        var nvme = new Part(98, "Ổ", 1, 5, true, Map.of("interface", "M.2 NVMe"));
        var one = build().with(Slot.STORAGE, sata);
        assertThat(RULES.get("TT-10").check(one).level()).isEqualTo(RuleLevel.PASS);
        assertThat(RULES.get("TT-10").check(one.with(Slot.STORAGE, nvme)).level()).isEqualTo(RuleLevel.WARNING);
    }

    @Test
    void an_eight_pin_connector_also_feeds_a_six_pin_card() {
        specs.get(Slot.GPU).putAll(Map.of("power_6pin", 1, "power_8pin", 1));
        assertThat(check("TT-12").level()).isEqualTo(RuleLevel.PASS);
        specs.get(Slot.GPU).put("power_8pin", 2);
        assertThat(check("TT-12").message()).endsWith("1 đầu 6 chân, 2 đầu 8 chân");
        specs.get(Slot.GPU).putAll(Map.of("power_6pin", 0, "power_8pin", 0, "power_16pin", 1));
        assertThat(check("TT-12").level()).isEqualTo(RuleLevel.ERROR);
    }

    @Test
    void something_must_drive_the_screen() {
        specs.get(Slot.CPU).put("has_igpu", false);
        assertThat(check("TT-15").level()).isEqualTo(RuleLevel.PASS);
        specs.remove(Slot.GPU);
        assertThat(check("TT-15").level()).isEqualTo(RuleLevel.ERROR);
        assertThat(build().missing()).containsExactly(Slot.GPU);
        specs.get(Slot.CPU).put("has_igpu", true);
        assertThat(check("TT-15").level()).isEqualTo(RuleLevel.PASS);
    }

    @Test
    void a_cooler_is_required_only_without_one_in_the_box() {
        specs.remove(Slot.COOLER);
        assertThat(build().missing()).containsExactly(Slot.COOLER);
        specs.get(Slot.CPU).put("includes_cooler", true);
        assertThat(build().missing()).isEmpty();
        specs.clear();
        assertThat(build().missing()).containsExactly(Slot.CPU, Slot.MAINBOARD, Slot.RAM, Slot.STORAGE, Slot.PSU,
                Slot.CASE);
    }

    @Test
    void every_part_must_be_in_stock() {
        quantity = 2;
        available = 1;
        assertThat(check("TT-16").message()).startsWith("CPU chỉ còn 1 sản phẩm. Mainboard chỉ còn 1 sản phẩm");
        available = 0;
        assertThat(check("TT-16").message()).startsWith("CPU đã hết hàng");
        var gone = new PcBuild(Map.of(Slot.CPU, List.of(new Part(1, "CPU", 1, 5, false, Map.of()))));
        assertThat(RULES.get("TT-16").check(gone).message()).isEqualTo("CPU không còn bán");
    }

    @Test
    void the_power_supply_follows_the_example_of_the_specification() {
        assertThat(PowerEstimate.of(build())).isEqualTo(new PowerEstimate(405, 550));
        specs.get(Slot.GPU).put("recommended_psu_w", 750);
        assertThat(PowerEstimate.of(build())).isEqualTo(new PowerEstimate(405, 750));
        specs.remove(Slot.GPU);
        assertThat(PowerEstimate.of(build())).isEqualTo(new PowerEstimate(185, 250));
        specs.clear();
        assertThat(PowerEstimate.of(build())).isEqualTo(new PowerEstimate(0, 0));
    }

    private RuleResult check(String code) {
        return RULES.get(code).check(build());
    }

    private PcBuild build() {
        var parts = new EnumMap<Slot, List<Part>>(Slot.class);
        specs.forEach((slot, values) -> parts.put(slot, List.of(
                new Part(slot.ordinal(), slot.getLabel(), quantity, available, true, values))));
        return new PcBuild(parts);
    }

    private static Object value(String text) {
        if (text.startsWith("[")) {
            return Arrays.asList(text.substring(1, text.length() - 1).split(","));
        }
        return text.matches("[0-9]+") ? (Object) Integer.valueOf(text)
                : text.matches("[0-9]+\\.[0-9]+") ? (Object) Double.valueOf(text) : text;
    }

    private static Map<Slot, Map<String, Object>> goodBuild() {
        var all = new EnumMap<Slot, Map<String, Object>>(Slot.class);
        all.put(Slot.CPU, Map.of("socket", "AM5", "cpu_series", "Ryzen 7000", "tdp_w", 125, "has_igpu", true,
                "includes_cooler", false));
        all.put(Slot.MAINBOARD, Map.ofEntries(Map.entry("socket", "AM5"),
                Map.entry("supported_cpu_series", List.of("Ryzen 7000", "Ryzen 9000")),
                Map.entry("bios_update_series", List.of("Ryzen 9000")), Map.entry("min_bios", "F20"),
                Map.entry("ddr", "DDR5"), Map.entry("ram_slots", 4), Map.entry("max_ram_gb", 192),
                Map.entry("board_size", "ATX"), Map.entry("m2_nvme_slots", 2), Map.entry("m2_sata_slots", 1),
                Map.entry("sata_ports", 4), Map.entry("pcie_x16_slots", 1)));
        all.put(Slot.RAM, Map.of("ddr", "DDR5", "form", "PC", "modules", 2, "capacity_gb", 32));
        all.put(Slot.GPU, Map.of("length_mm", 300, "thickness_slots", 2.5, "tdp_w", 220, "recommended_psu_w", 550,
                "power_6pin", 0, "power_8pin", 2, "power_16pin", 0));
        all.put(Slot.STORAGE, Map.of("interface", "M.2 NVMe"));
        all.put(Slot.PSU, Map.of("power_w", 550, "psu_size", "ATX", "power_6pin", 0, "power_8pin", 2,
                "power_16pin", 0));
        all.put(Slot.CASE, Map.of("supported_board_sizes", List.of("ATX", "Micro-ATX"), "max_gpu_length_mm", 330,
                "max_gpu_slots", 3, "max_cooler_height_mm", 165, "has_radiator_mount", true, "supported_radiators",
                List.of("240mm", "360mm"), "supported_psu_sizes", List.of("ATX")));
        all.put(Slot.COOLER, Map.of("kind", "Khí", "supported_sockets", List.of("AM5", "AM4"), "height_mm", 155,
                "max_tdp_w", 180));
        all.replaceAll((slot, values) -> new HashMap<>(values));
        return all;
    }

    private static Map<String, CompatibilityRule> rules() {
        try (var context = new AnnotationConfigApplicationContext(CompatibilityRule.class.getPackageName())) {
            return context.getBeansOfType(CompatibilityRule.class).values().stream()
                    .collect(Collectors.toMap(CompatibilityRule::code, Function.identity(), (a, b) -> a, TreeMap::new));
        }
    }
}
