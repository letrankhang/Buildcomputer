package com.buildpc.builder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class BuilderApiTest {

    private static final String CPU = """
            {"socket": "AM5", "cpu_series": "Ryzen 7000", "tdp_w": 125, "has_igpu": %s, "includes_cooler": true}""";
    private static final String BOARD = """
            {"socket": "%s", "supported_cpu_series": ["Ryzen 7000"], "ddr": "DDR5", "ram_slots": 4,
             "max_ram_gb": 192, "board_size": "ATX", "m2_nvme_slots": 2, "m2_sata_slots": 0, "sata_ports": 4,
             "pcie_x16_slots": 1}""";
    private static final String RAM = """
            {"ddr": "DDR5", "form": "PC", "modules": 2, "capacity_gb": 32}""";
    private static final String GPU = """
            {"length_mm": 300, "thickness_slots": 2.5, "tdp_w": 220, "recommended_psu_w": 500, "power_6pin": 0,
             "power_8pin": 1, "power_16pin": 0}""";
    private static final String PSU = """
            {"power_w": 550, "psu_size": "ATX", "power_6pin": 0, "power_8pin": 2, "power_16pin": 0}""";
    private static final String CASE = """
            {"supported_board_sizes": ["ATX"], "max_gpu_length_mm": 330, "max_gpu_slots": 3,
             "max_cooler_height_mm": 165, "has_radiator_mount": false, "supported_psu_sizes": ["ATX"]}""";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private final String mark = UUID.randomUUID().toString().substring(0, 8);
    private long brand;
    private long cpu;
    private long board;

    @BeforeEach
    void setUp() {
        brand = jdbc.queryForObject("insert into brand (name, slug, active) values (?, ?, true) returning id",
                Long.class, mark, mark);
        cpu = part("cpu", "CPU", CPU.formatted(true), 5);
        board = part("mainboard", "BoardAM5", BOARD.formatted("AM5"), 5);
    }

    @Test
    void a_complete_build_gets_its_price_and_power_in_under_a_second() throws Exception {
        var items = new ArrayList<>(List.of("CPU:%d:1".formatted(cpu), "MAINBOARD:%d:1".formatted(board),
                "RAM:%d:2".formatted(part("ram", "RAM", RAM, 5)),
                "GPU:%d:1".formatted(part("card-do-hoa", "GPU", GPU, 5)),
                "STORAGE:%d:1".formatted(part("o-cung", "SSD", "{\"interface\": \"M.2 NVMe\"}", 5)),
                "PSU:%d:1".formatted(part("nguon-may-tinh", "PSU", PSU, 5)),
                "CASE:%d:1".formatted(part("vo-may-tinh", "Case", CASE, 5))));
        check(items);
        var start = System.nanoTime();
        var body = text(check(items));
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(1));
        assertThat(JsonPath.<Boolean>read(body, "$.purchasable")).as(body).isTrue();
        assertThat(JsonPath.<Integer>read(body, "$.total")).isEqualTo(8_000_000);
        assertThat(JsonPath.<Integer>read(body, "$.estimatedWatt")).isEqualTo(405);
        assertThat(JsonPath.<Integer>read(body, "$.recommendedPsuWatt")).isEqualTo(550);
        assertThat(JsonPath.<List<String>>read(body, "$.items[*].slot")).containsExactly("CPU", "MAINBOARD", "RAM",
                "GPU", "STORAGE", "PSU", "CASE");
    }

    @Test
    void a_wrong_socket_keeps_both_parts_and_names_both_sockets() throws Exception {
        var intel = part("mainboard", "BoardIntel", BOARD.formatted("LGA1851"), 5);
        var body = text(check(List.of("CPU:%d:1".formatted(cpu), "MAINBOARD:%d:1".formatted(intel))));
        assertThat(JsonPath.<Boolean>read(body, "$.purchasable")).isFalse();
        assertThat(JsonPath.<List<String>>read(body, "$.results[?(@.rule == 'TT-01')].message"))
                .containsExactly("CPU dùng socket AM5, Mainboard dùng LGA1851");
        assertThat(JsonPath.<List<String>>read(body, "$.items[*].slot")).hasSize(2);
        assertThat(JsonPath.<List<String>>read(body, "$.missingSlots")).containsExactly("RAM", "STORAGE", "PSU",
                "CASE");
    }

    @Test
    void only_fitting_parts_are_offered_unless_the_customer_asks_for_all() throws Exception {
        part("mainboard", "BoardIntel", BOARD.formatted("LGA1851"), 5);
        var selected = "&selected=CPU:%d:1".formatted(cpu);
        assertThat(names(options("MAINBOARD", selected))).containsExactly("BoardAM5 " + mark);
        var all = options("MAINBOARD", selected + "&all=true");
        assertThat(names(all)).containsExactlyInAnyOrder("BoardAM5 " + mark, "BoardIntel " + mark);
        assertThat(JsonPath.<List<String>>read(all, "$.items[?(@.fits == false)].results[0].rule"))
                .containsExactly("TT-01");
    }

    @Test
    void the_first_part_can_be_chosen_without_any_other() throws Exception {
        assertThat(names(options("MAINBOARD", "&all=false&page=0"))).containsExactly("BoardAM5 " + mark);
    }

    @Test
    void a_cpu_without_graphics_is_offered_and_parts_in_stock_come_first() throws Exception {
        part("cpu", "CPU-F", CPU.formatted(false), 0);
        assertThat(names(options("CPU", "&selected=MAINBOARD:%d:1".formatted(board))))
                .containsExactly("CPU " + mark, "CPU-F " + mark);
    }

    @ParameterizedTest
    @CsvSource({"RAM:%d:1", "CPU:%d:2", "CPU:999999999:1", "CPU:%d:9"})
    void impossible_builds_are_refused(String item) throws Exception {
        assertThat(check(List.of(item.formatted(cpu))).getStatus()).isEqualTo(400);
        assertThat(mvc.perform(get("/api/v1/builder/parts?slot=RAM&selected=" + item.formatted(cpu))).andReturn()
                .getResponse().getStatus()).isEqualTo(400);
    }

    private long part(String category, String name, String specs, int stock) {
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

    private MockHttpServletResponse check(List<String> items) throws Exception {
        var body = items.stream().map(item -> item.split(":")).map(item ->
                "{\"slot\": \"%s\", \"variantId\": %s, \"quantity\": %s}".formatted(item[0], item[1], item[2])).toList();
        return mvc.perform(post("/api/v1/builder/check").contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\": [" + String.join(",", body) + "]}")).andReturn().getResponse();
    }

    private String options(String slot, String more) throws Exception {
        return text(mvc.perform(get("/api/v1/builder/parts?slot=" + slot + "&q=" + mark + more)).andReturn()
                .getResponse());
    }

    private static List<String> names(String body) {
        return JsonPath.read(body, "$.items[*].name");
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
