package com.buildpc.promotion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import com.buildpc.IntegrationTest;
import com.buildpc.builder.PartFixture;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class PromotionApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;

    private final List<Long> users = new ArrayList<>();
    private final Map<Long, Long> addresses = new HashMap<>();
    private PartFixture parts;
    private long customer;

    @BeforeEach
    void setUp() {
        jdbc.update("delete from shipping_rate");
        jdbc.update("insert into shipping_rate (province, fee) values ('HA_NOI', 50000)");
        parts = new PartFixture(jdbc);
        customer = user();
    }

    @AfterEach
    void tearDown() {
        for (var table : List.of("coupon_usage", "flash_sale_use", "flash_sale_item", "combo_item", "combo", "coupon",
                "promotion", "stock_reservation", "open_sale", "order_item", "order_status_history", "orders",
                "idempotency_key", "user_address", "shipping_rate")) {
            jdbc.update("delete from " + table);
        }
        users.forEach(user -> jdbc.update("delete from cart where user_id = ?", user));
        users.forEach(user -> jdbc.update("delete from app_user where id = ?", user));
        jdbc.update("delete from product_variant where sku like ?", "%" + parts.mark);
        jdbc.update("delete from product where slug like ?", "%" + parts.mark);
        jdbc.update("delete from brand where slug = ?", parts.mark);
        jdbc.update("delete from outbox_event");
    }

    @Test
    void the_example_of_the_specification_costs_8_750_000() throws Exception {
        jdbc.update("update product_variant set list_price = 10000000 where id = ?", parts.cpu);
        saveFlash(9_000_000, 5);
        saveCoupon(Map.of("code", "giam5", "percent", 5, "maxDiscount", 300_000));
        var preview = ok(preview(customer, "GIAM5", line(parts.cpu, 1)));
        assertThat(JsonPath.<Integer>read(preview, "$.subtotal")).isEqualTo(9_000_000);
        assertThat(JsonPath.<List<Integer>>read(preview, "$.discounts[*].amount")).containsExactly(300_000);
        assertThat(JsonPath.<Integer>read(preview, "$.total")).isEqualTo(8_750_000);
        var placed = place(customer, "GIAM5", 8_750_000, line(parts.cpu, 1));
        assertThat(placed.getStatus()).as(text(placed)).isEqualTo(201);
        assertThat(jdbc.queryForObject("select discount from order_item", Integer.class)).isEqualTo(300_000);
    }

    @Test
    void only_one_of_twenty_customers_gets_the_last_use() throws Exception {
        saveCoupon(Map.of("code", "LAST", "amount", 50_000, "totalUses", 1));
        jdbc.update("update stock set on_hand = 100 where variant_id = ?", parts.cpu);
        var buyers = Stream.generate(this::user).limit(20).toList();
        try (var pool = Executors.newFixedThreadPool(20)) {
            var answers = pool.invokeAll(buyers.stream().map(buyer -> (Callable<Integer>) () ->
                    place(buyer, "LAST", 1_000_000, line(parts.cpu, 1)).getStatus()).toList());
            var created = 0;
            for (var answer : answers) {
                assertThat(answer.get()).isIn(201, 409);
                created += answer.get() == 201 ? 1 : 0;
            }
            assertThat(created).isEqualTo(1);
        }
        assertThat(reserved()).isEqualTo(1);
    }

    @Test
    void one_customer_cannot_use_a_coupon_twice_at_once() throws Exception {
        saveCoupon(Map.of("code", "ONCE", "amount", 50_000, "usesPerCustomer", 1));
        Callable<Integer> order = () -> place(customer, "ONCE", 1_000_000, line(parts.cpu, 1)).getStatus();
        try (var pool = Executors.newFixedThreadPool(4)) {
            var statuses = new ArrayList<Integer>();
            for (var answer : pool.invokeAll(List.of(order, order, order, order))) {
                statuses.add(answer.get());
            }
            assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409);
        }
        assertThat(problem(preview(customer, "ONCE", line(parts.cpu, 1)))).contains("Bạn đã dùng hết lượt");
    }

    @Test
    void a_sold_out_flash_sale_goes_back_to_the_normal_price_and_a_cancelled_order_frees_it() throws Exception {
        saveFlash(700_000, 2);
        saveCoupon(Map.of("code", "BACK", "amount", 50_000, "totalUses", 1));
        assertThat(total(preview(customer, null, line(parts.cpu, 3)))).isEqualTo(3_050_000);
        var placed = place(customer, "BACK", 1_400_000, line(parts.cpu, 2));
        assertThat(placed.getStatus()).as(text(placed)).isEqualTo(201);
        assertThat(total(preview(customer, null, line(parts.cpu, 1)))).isEqualTo(1_050_000);
        assertThat(problem(preview(customer, "BACK", line(parts.cpu, 1)))).contains("hết lượt dùng");
        String code = JsonPath.read(text(placed), "$.code");
        assertThat(call(customer, "POST", "/orders/" + code + "/cancel", Map.of("reason", "x")).getStatus())
                .isEqualTo(200);
        assertThat(total(preview(customer, "BACK", line(parts.cpu, 1)))).isEqualTo(700_000);
    }

    @Test
    void a_combo_comes_before_the_coupon_of_a_category() throws Exception {
        save("combos", Map.of("schedule", schedule("CPU và bo mạch", true), "discount", 200_000,
                "items", List.of(item(sku("CPU"), Map.of("quantity", 1)), item(sku("BoardAM5"), Map.of("quantity", 1)))));
        saveCoupon(Map.of("code", "CPU10", "percent", 10, "scope", "CATEGORY", "targets", List.of("cpu")));
        var preview = ok(preview(customer, "CPU10", line(parts.cpu, 1), line(parts.board, 1)));
        assertThat(JsonPath.<List<Integer>>read(preview, "$.discounts[*].amount")).containsExactly(200_000, 90_000);
        assertThat(JsonPath.<List<Integer>>read(preview, "$.lines[*].discount")).containsExactly(190_000, 100_000);
        assertThat(problem(preview(customer, "CPU10", line(parts.board, 1)))).contains("không áp dụng");
        jdbc.update("insert into cart (user_id, updated_at) values (?, now())", customer);
        jdbc.update("insert into cart_item select c.id, v.id, 1, now() from cart c, product_variant v "
                + "where c.user_id = ? and v.sku like ?", customer, "%" + parts.mark);
        assertThat(JsonPath.<List<Integer>>read(ok(call(customer, "GET", "/cart", null)), "$.discounts[*].amount"))
                .containsExactly(200_000);
    }

    @Test
    void a_coupon_that_does_not_fit_says_why_and_is_refused() throws Exception {
        saveCoupon(Map.of("code", "BIG", "percent", 5, "minOrder", 5_000_000));
        saveCoupon(Map.of("code", "OFF", "percent", 5, "schedule", schedule("Tắt", false)));
        assertThat(problem(preview(customer, "BIG", line(parts.cpu, 1)))).contains("từ 5.000.000đ");
        assertThat(problem(preview(customer, "OFF", line(parts.cpu, 1)))).contains("không đúng hoặc đã hết hạn");
        assertThat(problem(preview(customer, "NONE", line(parts.cpu, 1)))).contains("không đúng hoặc đã hết hạn");
        var placed = place(customer, "BIG", 1_050_000, line(parts.cpu, 1));
        assertThat(placed.getStatus()).isEqualTo(409);
        assertThat(JsonPath.<String>read(text(placed), "$.code")).isEqualTo("COUPON_INVALID");
    }

    @Test
    void shoppers_see_the_flash_price_everywhere() throws Exception {
        saveFlash(700_000, 2);
        var product = ok(call(null, "GET", "/products/cpu-" + parts.mark, null));
        assertThat(JsonPath.<Integer>read(product, "$.variants[0].price")).isEqualTo(700_000);
        assertThat(JsonPath.<Integer>read(product, "$.variants[0].flashLeft")).isEqualTo(2);
        var cheap = ok(call(null, "GET", "/products?category=cpu&maxPrice=700000", null));
        assertThat(JsonPath.<List<String>>read(cheap, "$.items[*].slug")).contains("cpu-" + parts.mark);
        var current = ok(call(null, "GET", "/promotions", null));
        assertThat(JsonPath.<Integer>read(current, "$.flashSale[0].left")).isEqualTo(2);
    }

    @Test
    void mistakes_of_the_admin_are_refused_and_a_sold_price_cannot_be_dropped() throws Exception {
        saveFlash(700_000, 2);
        assertThat(admin("POST", "/admin/flash-sales", flash(600_000, 1)).getStatus()).isEqualTo(409);
        assertThat(admin("POST", "/admin/flash-sales", flash(1_000_000, 1)).getStatus()).isEqualTo(400);
        assertThat(admin("POST", "/admin/coupons", coupon(Map.of("code", "BOTH", "percent", 5, "amount", 5))).getStatus())
                .isEqualTo(400);
        saveCoupon(Map.of("code", "SAME", "percent", 5));
        assertThat(admin("POST", "/admin/coupons", coupon(Map.of("code", "same", "percent", 6))).getStatus())
                .isEqualTo(409);
        place(customer, null, 1_450_000, line(parts.cpu, 2));
        var id = jdbc.queryForObject("select promotion_id from flash_sale_item", Long.class);
        assertThat(admin("PUT", "/admin/flash-sales/" + id, flash(700_000, 1)).getStatus()).isEqualTo(409);
        assertThat(admin("PUT", "/admin/flash-sales/" + id, flash(650_000, 3)).getStatus()).isEqualTo(204);
        assertThat(admin("PUT", "/admin/combos/" + id, Map.of("schedule", schedule("A", true), "discount", 1,
                "items", List.of(item(sku("CPU"), Map.of("quantity", 2))))).getStatus()).isEqualTo(404);
        assertThat(JsonPath.<Integer>read(ok(admin("GET", "/admin/flash-sales", null)), "$[0].items[0].sold"))
                .isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"coupons", "flash-sales", "combos"})
    void only_people_with_the_permission_manage_promotions(String path) throws Exception {
        assertThat(call(customer, "GET", "/admin/" + path, null, "product:write").getStatus()).isEqualTo(403);
    }

    private void saveFlash(long price, int quantity) throws Exception {
        save("flash-sales", flash(price, quantity));
    }

    private Map<String, Object> flash(long price, int quantity) {
        return Map.of("schedule", schedule("Giờ vàng", true),
                "items", List.of(item(sku("CPU"), Map.of("price", price, "quantity", quantity))));
    }

    private void saveCoupon(Map<String, Object> fields) throws Exception {
        save("coupons", coupon(fields));
    }

    private static Map<String, Object> coupon(Map<String, Object> fields) {
        var coupon = new HashMap<String, Object>(Map.of("schedule", schedule("Mã", true), "minOrder", 0,
                "scope", "ORDER", "targets", List.of()));
        coupon.putAll(fields);
        return coupon;
    }

    private void save(String path, Object body) throws Exception {
        var saved = admin("POST", "/admin/" + path, body);
        assertThat(saved.getStatus()).as(text(saved)).isEqualTo(204);
    }

    private static Map<String, Object> schedule(String name, boolean active) {
        return Map.of("name", name, "startsAt", Instant.now().minusSeconds(60).toString(),
                "endsAt", Instant.now().plusSeconds(3600).toString(), "active", active);
    }

    private static Map<String, Object> item(String sku, Map<String, Object> rest) {
        var item = new HashMap<>(rest);
        item.put("sku", sku);
        return item;
    }

    private String sku(String name) {
        return name + "-" + parts.mark;
    }

    private static Map<String, Object> line(long variant, int quantity) {
        return Map.of("variantId", variant, "quantity", quantity);
    }

    @SafeVarargs
    private MockHttpServletResponse preview(long user, String coupon, Map<String, Object>... lines) throws Exception {
        var body = new HashMap<String, Object>(Map.of("province", "HA_NOI", "lines", List.of(lines)));
        body.put("couponCode", coupon);
        return call(user, "POST", "/orders/preview", body);
    }

    @SafeVarargs
    private MockHttpServletResponse place(long user, String coupon, long total, Map<String, Object>... lines)
            throws Exception {
        var body = new HashMap<String, Object>(Map.of("addressId", addresses.get(user), "paymentMethod", "COD",
                "note", "", "lines", List.of(lines), "expectedTotal", total));
        body.put("couponCode", coupon);
        return call(user, "POST", "/orders", body);
    }

    private MockHttpServletResponse admin(String method, String path, Object body) throws Exception {
        return call(customer, method, path, body, "promotion:write");
    }

    private MockHttpServletResponse call(Long user, String method, String path, Object body, String... permissions)
            throws Exception {
        var call = request(HttpMethod.valueOf(method), "/api/v1" + path).header("Idempotency-Key", UUID.randomUUID());
        if (user != null) {
            var granted = Stream.of(permissions).map(SimpleGrantedAuthority::new).toArray(GrantedAuthority[]::new);
            call.with(jwt().jwt(token -> token.subject(user.toString())).authorities(granted));
        }
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(call).andReturn().getResponse();
    }

    private int reserved() {
        return jdbc.queryForObject("select reserved from stock where variant_id = ?", Integer.class, parts.cpu);
    }

    private long user() {
        var id = jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                UUID.randomUUID() + "@example.com");
        users.add(id);
        addresses.put(id, jdbc.queryForObject("insert into user_address (user_id, recipient, phone, province, ward, "
                + "street, is_default) values (?, 'An', '0912345678', 'HA_NOI', 'P', '1 Phố Huế', false) returning id",
                Long.class, id));
        return id;
    }

    private static int total(MockHttpServletResponse response) throws Exception {
        return JsonPath.read(ok(response), "$.total");
    }

    private static String problem(MockHttpServletResponse response) throws Exception {
        return JsonPath.read(ok(response), "$.couponProblem");
    }

    private static String ok(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(text(response)).isEqualTo(200);
        return text(response);
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
