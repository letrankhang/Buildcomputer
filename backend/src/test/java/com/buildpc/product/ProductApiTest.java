package com.buildpc.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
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
class ProductApiTest {

    private static final Map<String, Object> RAM = Map.of("ddr", "DDR5", "form", "PC", "capacity_gb", 32, "modules", 2,
            "speed_mhz", 6000);

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;

    private String mark;
    private long brand;
    private long admin;

    @BeforeEach
    void setUp() {
        mark = UUID.randomUUID().toString().substring(0, 8);
        brand = jdbc.queryForObject("insert into brand (name, slug, active) values (?, ?, true) returning id",
                Long.class, "Hãng " + mark, "hang-" + mark);
        admin = jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'ADMIN' returning id", Long.class,
                mark + "@example.com");
    }

    @ParameterizedTest
    @CsvSource({"GET, products", "GET, products/1", "POST, products", "PUT, products/1", "DELETE, products/1",
        "POST, products/1/variants", "PUT, variants/1", "DELETE, variants/1"})
    void administration_needs_the_permission(String method, String path) throws Exception {
        var body = path.contains("variants") ? variant("A") : product("A");
        assertThat(call("order:read", method, path, body).getStatus()).isEqualTo(403);
    }

    @Test
    void a_product_goes_on_sale_once_it_has_a_variant() throws Exception {
        var form = product("RAM " + mark);
        form.put("active", true);
        assertError(send("POST", "products", form), 409, "PRODUCT_NOT_READY");
        form.put("active", false);
        var id = id(ok("POST", "products", form));
        var variant = id(ok("POST", "products/" + id + "/variants", variant("ram-" + mark)));
        form.put("active", true);
        form.put("version", 0);
        var saved = ok("PUT", "products/" + id, form);
        assertThat(JsonPath.<String>read(saved, "$.variants[0].sku")).isEqualTo(("RAM-" + mark).toUpperCase());
        assertThat(JsonPath.<Integer>read(saved, "$.variants[0].specs.capacity_gb")).isEqualTo(32);

        assertError(send("PUT", "products/" + id, form), 409, "CONCURRENT_UPDATE");
        assertError(send("DELETE", "variants/" + variant, null), 409, "LAST_VARIANT");
        var hidden = variant("ram-" + mark);
        hidden.put("active", false);
        hidden.put("version", 0);
        assertError(send("PUT", "variants/" + variant, hidden), 409, "LAST_VARIANT");

        assertThat(send("DELETE", "products/" + id, null).getStatus()).isEqualTo(204);
        assertError(send("GET", "products/" + id, null), 404, "NOT_FOUND");
    }

    @Test
    void every_wrong_field_of_a_variant_is_named() throws Exception {
        var id = id(ok("POST", "products", product("RAM " + mark)));
        var form = variant("ram-" + mark);
        form.put("specs", Map.of("ddr", "DDR9", "form", "PC", "capacity_gb", 32, "modules", 2, "color", "red"));
        form.put("salePrice", 1_000_000);
        form.put("saleFrom", "2030-01-02T00:00:00Z");
        form.put("saleUntil", "2030-01-01T00:00:00Z");
        var response = send("POST", "products/" + id + "/variants", form);
        assertError(response, 400, "VALIDATION_FAILED");
        assertThat(JsonPath.<List<String>>read(text(response), "$.errors[*].field")).containsExactly("specs.ddr",
                "specs.speed_mhz", "specs.color", "salePrice", "saleUntil");
    }

    @Test
    void a_code_belongs_to_one_variant() throws Exception {
        var id = id(ok("POST", "products", product("RAM " + mark)));
        ok("POST", "products/" + id + "/variants", variant("ram-" + mark));
        assertError(send("POST", "products/" + id + "/variants", variant("RAM-" + mark)), 409, "SKU_TAKEN");
    }

    @Test
    void price_changes_are_in_the_audit_log_and_other_changes_are_not() throws Exception {
        var id = id(ok("POST", "products", product("RAM " + mark)));
        var variant = id(ok("POST", "products/" + id + "/variants", variant("ram-" + mark)));
        var form = variant("ram-" + mark);
        form.put("version", 0);
        form.put("name", "Đen");
        ok("PUT", "variants/" + variant, form);
        assertThat(priceEntries()).isEqualTo(1);

        form.put("version", 1);
        form.put("salePrice", 900_000);
        form.put("saleFrom", "2020-01-01T00:00:00Z");
        form.put("saleUntil", "2120-01-01T00:00:00Z");
        var saved = ok("PUT", "variants/" + variant, form);
        assertThat(JsonPath.<Integer>read(saved, "$.price")).isEqualTo(900_000);
        assertThat(JsonPath.<Integer>read(saved, "$.listPrice")).isEqualTo(1_000_000);
        assertThat(priceEntries()).isEqualTo(2);
    }

    @Test
    void former_addresses_stay_with_their_product() throws Exception {
        var form = product("RAM " + mark);
        var id = id(ok("POST", "products", form));
        form.put("slug", "moi-" + mark);
        form.put("version", 0);
        ok("PUT", "products/" + id, form);
        assertThat(formerSlugs(id)).containsExactly("ram-" + mark);
        assertError(send("POST", "products", product("RAM " + mark)), 409, "SLUG_TAKEN");
        assertError(send("POST", "products", product("Mới " + mark)), 409, "SLUG_TAKEN");

        form.put("slug", "ram-" + mark);
        form.put("version", 1);
        ok("PUT", "products/" + id, form);
        assertThat(formerSlugs(id)).containsExactly("moi-" + mark);
    }

    @Test
    void a_category_with_other_specifications_is_refused() throws Exception {
        var form = product("RAM " + mark);
        var id = id(ok("POST", "products", form));
        ok("POST", "products/" + id + "/variants", variant("ram-" + mark));
        form.put("version", 0);
        form.put("categoryId", category("cpu"));
        assertError(send("PUT", "products/" + id, form), 409, "CATEGORY_SPECS_DIFFER");
        form.put("categoryId", 999_999);
        assertError(send("PUT", "products/" + id, form), 404, "NOT_FOUND");
    }

    @Test
    void products_are_found_by_name_code_and_parent_category() throws Exception {
        var id = id(ok("POST", "products", product("Kingston " + mark)));
        ok("POST", "products/" + id + "/variants", variant("ram-" + mark));
        for (var query : List.of("q=KINGSTON " + mark, "q=RAM-" + mark, "q=" + mark + "&active=false",
                "q=" + mark + "&categoryId=" + category("linh-kien"))) {
            var found = ok("GET", "products?" + query, null);
            assertThat(JsonPath.<List<Integer>>read(found, "$.items[*].id")).as(query).containsExactly((int) id);
            assertThat(JsonPath.<Integer>read(found, "$.items[0].lowestPrice")).isEqualTo(1_000_000);
        }
        for (var query : List.of("q=" + mark + "&active=true", "q=%25" + mark,
                "q=" + mark + "&categoryId=" + category("laptop"))) {
            assertThat(JsonPath.<Integer>read(ok("GET", "products?" + query, null), "$.total")).as(query).isZero();
        }
    }

    @Test
    void used_categories_and_brands_cannot_be_deleted() throws Exception {
        var form = product("Chuột " + mark);
        form.put("categoryId", category("phu-kien"));
        ok("POST", "products", form);
        assertError(send("DELETE", "brands/" + brand, null), 409, "BRAND_IN_USE");
    }

    @Test
    void a_category_with_products_cannot_be_deleted() throws Exception {
        var form = product("Chuột " + mark);
        form.put("categoryId", category("phu-kien"));
        ok("POST", "products", form);
        assertError(send("DELETE", "categories/" + category("phu-kien"), null), 409, "CATEGORY_IN_USE");
    }

    private Map<String, Object> product(String name) {
        return new HashMap<>(Map.of("categoryId", category("ram"), "brandId", brand, "name", name, "description", "",
                "warrantyMonths", 36, "warrantyPolicy", "", "active", false));
    }

    private static Map<String, Object> variant(String sku) {
        return new HashMap<>(Map.of("sku", sku, "name", "", "specs", RAM, "listPrice", 1_000_000, "position", 1,
                "active", true));
    }

    private long category(String slug) {
        return jdbc.queryForObject("select id from category where slug = ?", Long.class, slug);
    }

    private int priceEntries() {
        return jdbc.queryForObject("select count(*) from audit_log where action = 'PRICE_CHANGED' "
                + "and target_label = upper(?)", Integer.class, "ram-" + mark);
    }

    private List<String> formerSlugs(long productId) {
        return jdbc.queryForList("select slug from slug_history where product_id = ?", String.class, productId);
    }

    private static long id(String body) {
        return JsonPath.<Integer>read(body, "$.id");
    }

    private String ok(String method, String path, Object body) throws Exception {
        var response = send(method, path, body);
        assertThat(response.getStatus()).as(text(response)).isBetween(200, 201);
        return text(response);
    }

    private MockHttpServletResponse send(String method, String path, Object body) throws Exception {
        return call("product:write", method, path, body);
    }

    private MockHttpServletResponse call(String permission, String method, String path, Object body)
            throws Exception {
        var request = request(HttpMethod.valueOf(method), java.net.URI.create(
                "/api/v1/admin/" + path.replace(" ", "%20")))
                .with(jwt().jwt(token -> token.subject(String.valueOf(admin)))
                        .authorities(new SimpleGrantedAuthority(permission)));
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
