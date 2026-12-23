package com.buildpc.shop;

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
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@Transactional
class ShopApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired EntityManager entities;

    private String mark;
    private long brand;
    private long admin;

    @BeforeEach
    void setUp() throws Exception {
        mark = UUID.randomUUID().toString().substring(0, 8);
        admin = jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'ADMIN' returning id", Long.class,
                mark + "@example.com");
        brand = id(admin("POST", "brands", Map.of("name", "Hãng " + mark, "active", true)));
    }

    @Test
    void words_without_accents_find_the_product_in_any_order() throws Exception {
        product("Bộ nhớ Đỏ " + mark, 32, 2_000_000, true);
        assertThat(names("/products?q=" + mark + " do nho")).containsExactly("Bộ nhớ Đỏ " + mark);
        assertThat(names("/products?q=" + mark + " NHỚ")).hasSize(1);
        assertThat(names("/search/suggestions?q=" + mark, "$[*].name")).hasSize(1);
        assertThat(names("/products?q=" + mark + " xanh")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"%", "_", "\\", "'"})
    void special_characters_are_plain_text(String text) throws Exception {
        product("Bộ nhớ " + mark, 32, 2_000_000, true);
        assertThat(names("/products?q=" + mark + text)).isEmpty();
    }

    @Test
    void a_renamed_brand_and_product_are_found_by_the_new_name() throws Exception {
        product("Bộ nhớ " + mark, 32, 2_000_000, true);
        admin("PUT", "brands/" + brand, Map.of("name", "Sấm Sét " + mark, "active", true, "version", 0));
        assertThat(names("/products?q=sam set " + mark)).hasSize(1);
        assertThat(names("/products?q=hang " + mark)).isEmpty();
    }

    @Test
    void a_hidden_product_is_nowhere() throws Exception {
        product("Bộ nhớ " + mark, 32, 2_000_000, false);
        assertThat(names("/products?q=" + mark)).isEmpty();
        assertThat(status("/products/bo-nho-" + mark)).isEqualTo(404);
    }

    @Test
    void filters_narrow_the_list_and_count_products() throws Exception {
        product("Nhỏ " + mark, 16, 1_000_000, true);
        product("Lớn " + mark, 32, 2_000_000, true);
        var list = "/products?category=ram&brand=hang-" + mark;
        assertThat(names(list)).containsExactly("Lớn " + mark, "Nhỏ " + mark);
        assertThat(names(list + "&sort=CHEAPEST")).containsExactly("Nhỏ " + mark, "Lớn " + mark);
        assertThat(names(list + "&sort=DEAREST")).containsExactly("Lớn " + mark, "Nhỏ " + mark);
        assertThat(names(list + "&spec=capacity_gb:16")).containsExactly("Nhỏ " + mark);
        assertThat(names(list + "&spec=capacity_gb:16&spec=capacity_gb:32")).hasSize(2);
        assertThat(names(list + "&spec=capacity_gb:16&spec=ddr:DDR4")).isEmpty();
        assertThat(names(list + "&minPrice=1500000")).containsExactly("Lớn " + mark);
        assertThat(names(list + "&maxPrice=1500000")).containsExactly("Nhỏ " + mark);
        assertThat(names("/products?category=linh-kien&brand=hang-" + mark)).hasSize(2);
        assertThat(names("/products?brand=khong-co-" + mark)).isEmpty();

        var filters = read("/categories/ram/filters");
        assertThat(JsonPath.<List<Integer>>read(filters, "$.brands[?(@.value == 'hang-%s')].count".formatted(mark)))
                .containsExactly(2);
        assertThat(JsonPath.<List<String>>read(filters, "$.specs[?(@.code == 'capacity_gb')].options[*].text"))
                .containsSubsequence("16 GB", "32 GB");
        assertThat(status("/products?category=khong-co")).isEqualTo(404);
    }

    @Test
    void a_choice_with_a_comma_stays_one_choice() throws Exception {
        jdbc.update("update spec_definition set options = '[\"PC\", \"PC, Laptop\"]' where code = 'form'");
        var id = product("Bộ nhớ " + mark, 32, 2_000_000, true);
        jdbc.update("update product_variant set specs = specs || '{\"form\": \"PC, Laptop\"}' where product_id = ?", id);
        assertThat(names("/products?category=ram&q=" + mark + "&spec=form:PC, Laptop")).hasSize(1);
        assertThat(names("/products?category=ram&q=" + mark + "&spec=form:PC")).isEmpty();
    }

    @Test
    void the_sale_price_counts_only_while_the_sale_runs() throws Exception {
        var id = product("Bộ nhớ " + mark, 32, 2_000_000, true);
        jdbc.update("update product_variant set sale_price = 1500000, sale_from = now() - interval '1 day', "
                + "sale_until = now() + interval '1 day' where product_id = ?", id);
        assertThat(prices()).containsExactly(1_500_000);
        jdbc.update("update product_variant set sale_until = now() - interval '1 hour' where product_id = ?", id);
        assertThat(prices()).containsExactly(2_000_000);
    }

    @Test
    void availability_follows_the_stock_without_telling_the_amount() throws Exception {
        var id = product("Bộ nhớ " + mark, 32, 2_000_000, true);
        var variant = jdbc.queryForObject("select id from product_variant where product_id = ?", Long.class, id);
        assertThat(availability(variant)).isEqualTo("OUT_OF_STOCK");
        jdbc.update("update product_variant set coming_soon = true where id = ?", variant);
        assertThat(availability(variant)).isEqualTo("COMING_SOON");
        jdbc.update("insert into stock (warehouse_id, variant_id, on_hand) select min(id), ?, 3 from warehouse",
                variant);
        assertThat(availability(variant)).isEqualTo("IN_STOCK");
        assertThat(read("/products/bo-nho-" + mark)).doesNotContain("onHand", "\"available\"");
    }

    @Test
    void a_card_shows_the_specifications_customers_filter_by() throws Exception {
        product("Bộ nhớ " + mark, 32, 2_000_000, true);
        assertThat(names("/products?q=" + mark, "$.items[0].highlights[*]"))
                .containsExactly("DDR5", "PC", "32 GB", "6000 MHz");
    }

    @Test
    void an_old_address_leads_to_the_product_with_its_new_address() throws Exception {
        var name = "Bộ nhớ " + mark;
        var id = product(name, 32, 2_000_000, true);
        var form = form(name, true);
        form.put("slug", "ten-moi-" + mark);
        form.put("version", version(id));
        admin("PUT", "products/" + id, form);
        assertThat(JsonPath.<String>read(read("/products/bo-nho-" + mark), "$.slug")).isEqualTo("ten-moi-" + mark);
        var product = read("/products/ten-moi-" + mark);
        assertThat(JsonPath.<List<String>>read(product, "$.categories[*].slug")).containsExactly("linh-kien", "ram");
        assertThat(JsonPath.<List<String>>read(product, "$.variants[0].specs[*].value")).contains("32 GB", "DDR5");
    }

    private long product(String name, int capacity, long price, boolean active) throws Exception {
        var id = id(admin("POST", "products", form(name, false)));
        admin("POST", "products/" + id + "/variants", Map.of("sku", UUID.randomUUID().toString(), "name", "",
                "specs", Map.of("ddr", "DDR5", "form", "PC", "capacity_gb", capacity, "modules", 2,
                        "speed_mhz", 6000), "listPrice", price, "position", 1, "active", true));
        if (active) {
            var form = form(name, true);
            form.put("version", version(id));
            admin("PUT", "products/" + id, form);
        }
        return id;
    }

    private int version(long productId) throws Exception {
        return JsonPath.read(admin("GET", "products/" + productId, null), "$.version");
    }

    private Map<String, Object> form(String name, boolean active) {
        var ram = jdbc.queryForObject("select id from category where slug = 'ram'", Long.class);
        return new HashMap<>(Map.of("categoryId", ram, "brandId", brand, "name", name, "description", "",
                "warrantyMonths", 36, "warrantyPolicy", "", "active", active));
    }

    private List<Integer> prices() throws Exception {
        return JsonPath.read(read("/products?q=" + mark), "$.items[*].price");
    }

    private String availability(long variant) throws Exception {
        return JsonPath.read(read("/products/availability?ids=" + variant), "$[0].availability");
    }

    private List<String> names(String path) throws Exception {
        return names(path, "$.items[*].name");
    }

    private List<String> names(String path, String where) throws Exception {
        return JsonPath.read(read(path), where);
    }

    private String read(String path) throws Exception {
        entities.flush();
        entities.clear();
        var response = mvc.perform(get("/api/v1" + path.split("\\?")[0]).queryParams(params(path))).andReturn()
                .getResponse();
        var text = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(text).isEqualTo(200);
        return text;
    }

    private int status(String path) throws Exception {
        return mvc.perform(get("/api/v1" + path.split("\\?")[0]).queryParams(params(path))).andReturn()
                .getResponse().getStatus();
    }

    private static MultiValueMap<String, String> params(String path) {
        var params = new LinkedMultiValueMap<String, String>();
        if (path.contains("?")) {
            for (var pair : path.substring(path.indexOf('?') + 1).split("&")) {
                params.add(pair.split("=", 2)[0], pair.split("=", 2)[1]);
            }
        }
        return params;
    }

    private String admin(String method, String path, Object body) throws Exception {
        var call = request(HttpMethod.valueOf(method), "/api/v1/admin/" + path).with(jwt()
                .jwt(token -> token.subject(String.valueOf(admin)))
                .authorities(new SimpleGrantedAuthority("product:write"), new SimpleGrantedAuthority("catalog:write")));
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        var response = mvc.perform(call).andReturn().getResponse();
        var text = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(text).isBetween(200, 299);
        return text;
    }

    private static long id(String text) {
        return JsonPath.<Integer>read(text, "$.id");
    }
}
