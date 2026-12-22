package com.buildpc.cart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.buildpc.cart.service.CartService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@Transactional
class CartApiTest {

    private static final String ORIGIN = "http://localhost";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired CartService carts;
    @Autowired EntityManager entities;

    private long customer;
    private long mouse;
    private long cable;

    @BeforeEach
    void setUp() {
        customer = user();
        mouse = variant(5, 1000);
        cable = variant(3, 200);
    }

    @Test
    void a_guest_keeps_the_cart_through_a_cookie_that_scripts_cannot_read() throws Exception {
        var response = ok(send(null, null, "POST", "/items", add(mouse, 2)));
        var cookie = response.getCookie("guest_cart");
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from cart where guest_key_hash = ?", Integer.class,
                cookie.getValue())).isZero();
        ok(send(null, cookie, "POST", "/items", add(cable, 1)));

        var cart = text(ok(send(null, cookie, "GET", "", null)));
        assertThat(JsonPath.<Integer>read(cart, "$.count")).isEqualTo(3);
        assertThat(JsonPath.<Integer>read(cart, "$.subtotal")).isEqualTo(2200);
        assertThat(JsonPath.<Boolean>read(cart, "$.ready")).isTrue();
        assertThat(count(text(ok(send(null, null, "GET", "", null))))).isZero();
        assertThat(count(text(ok(send(null, new Cookie("guest_cart", "guess"), "GET", "", null))))).isZero();
    }

    @Test
    void a_cart_is_seen_only_by_its_owner() throws Exception {
        ok(send(customer, null, "POST", "/items", add(mouse, 1)));
        assertThat(count(text(ok(send(user(), null, "GET", "", null))))).isZero();
        assertError(send(user(), null, "PUT", "/items/" + mouse, Map.of("quantity", 2)), 404, "NOT_FOUND");
    }

    @Test
    void adding_stops_at_the_stock_and_changing_too() throws Exception {
        ok(send(customer, null, "POST", "/items", add(mouse, 4)));
        var refused = send(customer, null, "POST", "/items", add(mouse, 2));
        assertError(refused, 409, "STOCK_NOT_ENOUGH");
        assertThat(text(refused)).contains("Chỉ còn 5 sản phẩm, giỏ đang có 4");
        assertError(send(customer, null, "PUT", "/items/" + mouse, Map.of("quantity", 6)), 409, "STOCK_NOT_ENOUGH");
        ok(send(customer, null, "PUT", "/items/" + mouse, Map.of("quantity", 5)));
        assertThat(count(text(ok(send(customer, null, "DELETE", "/items/" + mouse, null))))).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, 100})
    void a_senseless_quantity_is_refused(int quantity) throws Exception {
        assertError(send(customer, null, "POST", "/items", add(mouse, quantity)), 400, "VALIDATION_FAILED");
    }

    @Test
    void hidden_goods_cannot_be_added_and_block_the_cart_that_has_them() throws Exception {
        ok(send(customer, null, "POST", "/items", add(mouse, 1)));
        ok(send(customer, null, "POST", "/items", add(cable, 3)));
        jdbc.update("update product_variant set active = false where id = ?", mouse);
        jdbc.update("update stock set on_hand = 2 where variant_id = ?", cable);
        assertError(send(customer, null, "POST", "/items", add(mouse, 1)), 404, "NOT_FOUND");
        var cart = text(ok(send(customer, null, "GET", "", null)));
        assertThat(JsonPath.<List<String>>read(cart, "$.lines[*].problem")).containsExactly("NOT_SOLD", "NOT_ENOUGH");
        assertThat(JsonPath.<Integer>read(cart, "$.lines[1].available")).isEqualTo(2);
        assertThat(JsonPath.<Boolean>read(cart, "$.ready")).isFalse();
    }

    @Test
    void merging_never_exceeds_the_stock_and_happens_once() throws Exception {
        ok(send(customer, null, "POST", "/items", add(mouse, 3)));
        var cookie = ok(send(null, null, "POST", "/items", add(mouse, 4))).getCookie("guest_cart");
        ok(send(null, cookie, "POST", "/items", add(cable, 1)));

        var merged = ok(send(customer, cookie, "POST", "/merge", null));
        assertThat(JsonPath.<Integer>read(text(merged), "$.added")).isEqualTo(3);
        assertThat(JsonPath.<Boolean>read(text(merged), "$.reduced")).isTrue();
        assertThat(merged.getCookie("guest_cart").getMaxAge()).isZero();
        var quantities = "$.lines[*].quantity";
        assertThat(JsonPath.<List<Integer>>read(text(ok(send(customer, null, "GET", "", null))), quantities))
                .containsExactlyInAnyOrder(5, 1);

        ok(send(customer, cookie, "POST", "/merge", null));
        assertThat(count(text(ok(send(customer, null, "GET", "", null))))).isEqualTo(6);
        assertThat(count(text(ok(send(null, cookie, "GET", "", null))))).isZero();
    }

    @Test
    void other_websites_cannot_change_a_cart() throws Exception {
        for (var origin : new String[] {null, "https://evil.example"}) {
            assertError(send(null, null, "POST", "/items", add(mouse, 1), origin), 403, "ORIGIN_NOT_ALLOWED");
        }
        assertError(send(null, null, "POST", "/merge", null), 401, "UNAUTHENTICATED");
    }

    @Test
    void abandoned_guest_carts_are_deleted_and_account_carts_stay() throws Exception {
        var cookie = ok(send(null, null, "POST", "/items", add(mouse, 1))).getCookie("guest_cart");
        ok(send(customer, null, "POST", "/items", add(mouse, 1)));
        jdbc.update("update cart set updated_at = updated_at - interval '31 days'");
        carts.deleteAbandonedGuestCarts();
        assertThat(count(text(ok(send(null, cookie, "GET", "", null))))).isZero();
        assertThat(count(text(ok(send(customer, null, "GET", "", null))))).isEqualTo(1);
    }

    private long user() {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                UUID.randomUUID() + "@example.com");
    }

    private long variant(int stock, long price) {
        var key = UUID.randomUUID().toString();
        var id = jdbc.queryForObject("""
                with b as (insert into brand (name, slug, active) values (?, ?, true) returning id),
                p as (insert into product (category_id, brand_id, name, slug, description, warranty_months,
                                           warranty_policy, active, version, created_at)
                      select c.id, b.id, 'Hàng', ?, '', 0, '', true, 0, now() from category c, b
                       where c.slug = 'phu-kien' returning id)
                insert into product_variant (product_id, sku, name, specs, list_price, position, active, coming_soon,
                                             search_text, version)
                select p.id, ?, '', '{}', ?, 1, true, false, '', 0 from p returning id
                """, Long.class, key, key, key, key, price);
        jdbc.update("insert into stock (warehouse_id, variant_id, on_hand) select min(id), ?, ? from warehouse", id,
                stock);
        return id;
    }

    private static Map<String, Object> add(long variant, int quantity) {
        return Map.of("variantId", variant, "quantity", quantity);
    }

    private MockHttpServletResponse send(Long user, Cookie cookie, String method, String path, Object body)
            throws Exception {
        return send(user, cookie, method, path, body, ORIGIN);
    }

    private MockHttpServletResponse send(Long user, Cookie cookie, String method, String path, Object body,
            String origin) throws Exception {
        entities.clear();
        var call = request(HttpMethod.valueOf(method), "/api/v1/cart" + path);
        if (user != null) {
            call.with(jwt().jwt(token -> token.subject(user.toString())));
        }
        if (cookie != null) {
            call.cookie(cookie);
        }
        if (origin != null) {
            call.header("Origin", origin);
        }
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(call).andReturn().getResponse();
    }

    private static MockHttpServletResponse ok(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(text(response)).isEqualTo(200);
        return response;
    }

    private static int count(String cart) {
        return JsonPath.read(cart, "$.count");
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    private static void assertError(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).as(text(response)).isEqualTo(status);
        assertThat(JsonPath.<String>read(text(response), "$.code")).isEqualTo(code);
    }
}
