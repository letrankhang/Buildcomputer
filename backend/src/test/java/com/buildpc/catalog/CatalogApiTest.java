package com.buildpc.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.buildpc.catalog.service.SpecService;
import com.buildpc.common.exception.FieldErrorItem;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@Transactional
class CatalogApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SpecService specs;
    @Autowired JsonMapper json;

    @ParameterizedTest
    @CsvSource({"GET, categories", "POST, categories", "PUT, categories/1", "DELETE, categories/1", "GET, brands",
        "POST, brands", "PUT, brands/1", "DELETE, brands/1", "GET, spec-definitions?categoryId=1",
        "POST, spec-definitions", "PUT, spec-definitions/1", "DELETE, spec-definitions/1"})
    void administration_needs_the_permission(String method, String path) throws Exception {
        var body = path.startsWith("spec") ? (method.equals("POST") ? newSpec(1, "a", "TEXT") : spec(false, List.of()))
                : category(null, "A");
        assertThat(call("user:manage", method, path, body).getStatus()).isEqualTo(403);
    }

    @Test
    void everyone_sees_the_visible_tree_in_order() throws Exception {
        var laptop = id("laptop");
        var hidden = JsonPath.<Integer>read(text(ok("POST", "categories", category(laptop, "Laptop cũ"))), "$.id");
        var form = category(laptop, "Laptop cũ");
        form.put("active", false);
        ok("PUT", "categories/" + hidden, form);

        var body = text(mvc.perform(get("/api/v1/categories")).andReturn().getResponse());
        assertThat(JsonPath.<List<String>>read(body, "$[*].slug"))
                .containsExactly("pc", "laptop", "linh-kien", "phu-kien");
        assertThat(JsonPath.<List<String>>read(body, "$[1].children[*].slug"))
                .containsExactly("laptop-gaming", "laptop-van-phong", "laptop-do-hoa", "laptop-mong-nhe");
    }

    @Test
    void slug_comes_from_the_name_and_is_unique() throws Exception {
        var name = "Đồ chơi SỐ " + UUID.randomUUID().toString().substring(0, 8) + "!";
        var created = text(ok("POST", "categories", category(null, name)));
        assertThat(JsonPath.<String>read(created, "$.slug")).startsWith("do-choi-so-").matches("[a-z0-9-]+[a-z0-9]");
        assertError(admin("POST", "categories", category(null, name)), 409, "SLUG_TAKEN");
        assertError(admin("POST", "categories", category(null, "電腦")), 400, "SLUG_REQUIRED");
    }

    @Test
    void the_tree_has_two_levels() throws Exception {
        assertError(admin("POST", "categories", category(id("cpu"), "Con")), 400, "CATEGORY_TOO_DEEP");
        assertError(admin("PUT", "categories/" + id("linh-kien"), category(id("pc"), "X")), 400, "CATEGORY_TOO_DEEP");
        assertError(admin("PUT", "categories/" + id("pc"), category(id("pc"), "X")), 400, "CATEGORY_TOO_DEEP");
        assertError(admin("PUT", "categories/" + id("cpu"), category(id("pc"), "X")), 409, "CATEGORY_HAS_SPECS");
        assertError(admin("POST", "categories", category(999_999L, "X")), 404, "NOT_FOUND");
    }

    @Test
    void only_unused_categories_can_be_deleted() throws Exception {
        assertError(admin("DELETE", "categories/" + id("cpu"), null), 409, "CATEGORY_BUILT_IN");
        assertError(admin("DELETE", "categories/" + id("laptop"), null), 409, "CATEGORY_IN_USE");
        assertThat(admin("DELETE", "categories/" + id("phu-kien"), null).getStatus()).isEqualTo(204);
    }

    @Test
    void brands_are_managed_and_hidden_ones_are_not_public() throws Exception {
        var name = "Hãng " + UUID.randomUUID();
        var brand = JsonPath.<Integer>read(text(ok("POST", "brands", brand(name, true))), "$.id");
        assertThat(publicBrands()).contains(name);
        ok("PUT", "brands/" + brand, brand(name, false));
        assertThat(publicBrands()).doesNotContain(name);
        assertError(admin("POST", "brands", brand(name, true)), 409, "SLUG_TAKEN");
        assertThat(admin("DELETE", "brands/" + brand, null).getStatus()).isEqualTo(204);
        assertError(admin("DELETE", "brands/" + brand, null), 404, "NOT_FOUND");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "cpu            | socket cpu_series tdp_w has_igpu includes_cooler",
        "mainboard      | socket chipset supported_cpu_series ddr ram_slots max_ram_gb board_size m2_nvme_slots "
                + "m2_sata_slots sata_ports pcie_x16_slots",
        "ram            | ddr form capacity_gb modules speed_mhz",
        "card-do-hoa    | length_mm thickness_slots tdp_w recommended_psu_w power_6pin power_8pin power_16pin",
        "o-cung         | interface size capacity_gb",
        "nguon-may-tinh | power_w psu_size power_6pin power_8pin power_16pin sata_power",
        "vo-may-tinh    | supported_board_sizes max_gpu_length_mm max_gpu_slots max_cooler_height_mm "
                + "has_radiator_mount supported_psu_sizes",
        "tan-nhiet      | kind supported_sockets max_tdp_w",
        "laptop-gaming  | cpu cpu_family ram_gb gpu has_dedicated_gpu ssd_gb screen_inch battery_wh os",
    })
    void built_in_specifications_must_be_filled_in(String slug, String required) {
        assertThat(specs.check(id(slug), Map.of())).extracting(FieldErrorItem::field)
                .containsExactlyInAnyOrder(required.split(" "));
    }

    @Test
    void some_values_are_needed_only_for_one_kind_of_part() throws Exception {
        var cooler = new HashMap<String, Object>(Map.of("supported_sockets", List.of("AM5"), "max_tdp_w", 200));
        cooler.put("kind", "Khí");
        assertThat(specs.check(id("tan-nhiet"), cooler)).extracting(FieldErrorItem::field)
                .containsExactly("height_mm");
        cooler.put("kind", "Nước");
        assertThat(specs.check(id("tan-nhiet"), cooler)).extracting(FieldErrorItem::field)
                .containsExactly("radiator");

        var kind = jdbc.queryForObject("select id from spec_definition where category_id = ? and code = 'kind'",
                Long.class, id("tan-nhiet"));
        assertError(admin("PUT", "spec-definitions/" + kind, spec(true, List.of("Nước"))), 409, "SPEC_BUILT_IN");
    }

    @Test
    void every_wrong_value_is_named() {
        var good = new HashMap<String, Object>(Map.of("socket", "AM5", "cpu_series", "Ryzen 9000", "tdp_w", 125,
                "has_igpu", true, "includes_cooler", false));
        assertThat(specs.check(id("cpu"), good)).isEmpty();

        good.putAll(Map.of("socket", "AM6", "tdp_w", "125", "has_igpu", "yes", "cores", -1, "boost_ghz", Double.NaN,
                "color", "red"));
        assertThat(specs.check(id("cpu"), good)).extracting(FieldErrorItem::field)
                .containsExactly("socket", "tdp_w", "has_igpu", "cores", "boost_ghz", "color");

        assertThat(specs.check(id("tan-nhiet"), Map.of("kind", "Khí", "supported_sockets", List.of("AM5", "AM5"),
                "max_tdp_w", 200, "height_mm", 155))).extracting(FieldErrorItem::field).containsExactly("supported_sockets");
    }

    @Test
    void a_new_socket_appears_wherever_sockets_are_compared() throws Exception {
        var options = List.of("AM5", "AM6");
        var socket = jdbc.queryForObject("select id from spec_definition where category_id = ? and code = 'socket'",
                Long.class, id("cpu"));
        ok("PUT", "spec-definitions/" + socket, spec(true, options));
        for (var slug : List.of("mainboard", "tan-nhiet")) {
            var body = text(ok("GET", "spec-definitions?categoryId=" + id(slug), null));
            assertThat(JsonPath.<List<List<String>>>read(body, "$[?(@.code =~ /.*sockets?/)].options"))
                    .containsExactly(options);
        }
    }

    @Test
    void specifications_of_the_builder_stay_required() throws Exception {
        var tdp = jdbc.queryForObject("select id from spec_definition where category_id = ? and code = 'tdp_w'",
                Long.class, id("cpu"));
        assertError(admin("PUT", "spec-definitions/" + tdp, spec(false, List.of())), 409, "SPEC_BUILT_IN");
        assertError(admin("DELETE", "spec-definitions/" + tdp, null), 409, "SPEC_BUILT_IN");
    }

    @Test
    void own_specifications_are_added_to_a_category_and_its_children() throws Exception {
        var laptop = id("laptop");
        var created = text(ok("POST", "spec-definitions", newSpec(laptop, "webcam", "TEXT")));
        var gaming = text(ok("GET", "spec-definitions?categoryId=" + id("laptop-gaming"), null));
        assertThat(JsonPath.<List<String>>read(gaming, "$[*].code")).contains("webcam", "ram_gb");

        assertError(admin("POST", "spec-definitions", newSpec(id("laptop-gaming"), "webcam", "TEXT")), 409,
                "SPEC_CODE_TAKEN");
        assertError(admin("POST", "spec-definitions", newSpec(laptop, "color", "CHOICE")), 400, "SPEC_OPTIONS");
        var id = JsonPath.<Integer>read(created, "$.id");
        var filter = spec(false, List.of());
        filter.put("filterable", true);
        assertError(admin("PUT", "spec-definitions/" + id, filter), 400, "SPEC_NOT_FILTERABLE");
        assertThat(admin("DELETE", "spec-definitions/" + id, null).getStatus()).isEqualTo(204);
    }

    private long id(String slug) {
        return jdbc.queryForObject("select id from category where slug = ?", Long.class, slug);
    }

    private static Map<String, Object> category(Long parentId, String name) {
        var body = new HashMap<String, Object>(Map.of("name", name, "position", 9, "active", true));
        body.put("parentId", parentId);
        return body;
    }

    private static Map<String, Object> brand(String name, boolean active) {
        return Map.of("name", name, "active", active);
    }

    private static Map<String, Object> spec(boolean required, List<String> options) {
        return new HashMap<>(Map.of("label", "Nhãn", "options", options, "required", required, "filterable", false,
                "position", 50));
    }

    private static Map<String, Object> newSpec(long categoryId, String code, String type) {
        return Map.of("categoryId", categoryId, "code", code, "type", type, "details", spec(false, List.of()));
    }

    private List<String> publicBrands() throws Exception {
        return JsonPath.read(text(mvc.perform(get("/api/v1/brands")).andReturn().getResponse()), "$[*].name");
    }

    private MockHttpServletResponse ok(String method, String path, Object body) throws Exception {
        var response = admin(method, path, body);
        assertThat(response.getStatus()).as(text(response)).isBetween(200, 201);
        return response;
    }

    private MockHttpServletResponse admin(String method, String path, Object body) throws Exception {
        return call("product:write", method, path, body);
    }

    private MockHttpServletResponse call(String permission, String method, String path, Object body)
            throws Exception {
        var request = request(HttpMethod.valueOf(method), "/api/v1/admin/" + path)
                .with(jwt().authorities(new SimpleGrantedAuthority(permission)));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request).andReturn().getResponse();
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    private static void assertError(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).as(text(response)).isEqualTo(status);
        assertThat(JsonPath.<String>read(text(response), "$.code")).isEqualTo(code);
    }
}
