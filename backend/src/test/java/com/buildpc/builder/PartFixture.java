package com.buildpc.builder;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

public class PartFixture {

    static final String CPU = """
            {"socket": "AM5", "cpu_series": "Ryzen 7000", "tdp_w": 125, "has_igpu": %s, "includes_cooler": true}""";
    static final String BOARD = """
            {"socket": "%s", "supported_cpu_series": ["Ryzen 7000"], "ddr": "DDR5", "ram_slots": 4,
             "max_ram_gb": 192, "board_size": "ATX", "m2_nvme_slots": 2, "m2_sata_slots": 0, "sata_ports": 4,
             "pcie_x16_slots": 1}""";
    static final String RAM = """
            {"ddr": "DDR5", "form": "PC", "modules": 2, "capacity_gb": 32}""";
    static final String GPU = """
            {"length_mm": 300, "thickness_slots": 2.5, "tdp_w": 220, "recommended_psu_w": 500, "power_6pin": 0,
             "power_8pin": 1, "power_16pin": 0}""";
    static final String PSU = """
            {"power_w": 550, "psu_size": "ATX", "power_6pin": 0, "power_8pin": 2, "power_16pin": 0}""";
    static final String CASE = """
            {"supported_board_sizes": ["ATX"], "max_gpu_length_mm": 330, "max_gpu_slots": 3,
             "max_cooler_height_mm": 165, "has_radiator_mount": false, "supported_psu_sizes": ["ATX"]}""";

    public final String mark = UUID.randomUUID().toString().substring(0, 8);
    public final long cpu;
    public final long board;

    private final JdbcTemplate jdbc;
    private final long brand;

    public PartFixture(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        brand = jdbc.queryForObject("insert into brand (name, slug, active) values (?, ?, true) returning id",
                Long.class, mark, mark);
        cpu = part("cpu", "CPU", CPU.formatted(true), 5);
        board = part("mainboard", "BoardAM5", BOARD.formatted("AM5"), 5);
    }

    public List<String> completeBuild() {
        return List.of("CPU:%d:1".formatted(cpu), "MAINBOARD:%d:1".formatted(board),
                "RAM:%d:2".formatted(part("ram", "RAM", RAM, 5)),
                "GPU:%d:1".formatted(part("card-do-hoa", "GPU", GPU, 5)),
                "STORAGE:%d:1".formatted(part("o-cung", "SSD", "{\"interface\": \"M.2 NVMe\"}", 5)),
                "PSU:%d:1".formatted(part("nguon-may-tinh", "PSU", PSU, 5)),
                "CASE:%d:1".formatted(part("vo-may-tinh", "Case", CASE, 5)));
    }

    public long part(String category, String name, String specs, int stock) {
        var product = jdbc.queryForObject("insert into product (category_id, brand_id, name, slug, description, "
                + "warranty_months, warranty_policy, active, version, created_at) select id, ?, ?, ?, '', 0, '', true, "
                + "0, now() from category where slug = ? returning id", Long.class, brand, name + " " + mark,
                (name + "-" + mark).toLowerCase(Locale.ROOT), category);
        var id = jdbc.queryForObject("insert into product_variant (product_id, sku, name, specs, list_price, position, "
                + "active, coming_soon, search_text, version) values (?, ?, '', ?::jsonb, 1000000, 1, true, false, '', "
                + "0) returning id", Long.class, product, name + "-" + mark, specs);
        jdbc.update("insert into stock (warehouse_id, variant_id, on_hand, reserved, low_threshold) "
                + "select id, ?, ?, 0, 0 from warehouse order by id limit 1", id, stock);
        return id;
    }

    public static String json(List<String> items) {
        return "[" + String.join(",", items.stream().map(item -> item.split(":")).map(item ->
                "{\"slot\": \"%s\", \"variantId\": %s, \"quantity\": %s}".formatted(item[0], item[1], item[2]))
                .toList()) + "]";
    }
}
