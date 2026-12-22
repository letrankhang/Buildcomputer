package com.buildpc.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class ReportApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private long customer;

    @BeforeEach
    void setUp() {
        customer = jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                UUID.randomUUID() + "@example.com");
    }

    @Test
    void revenue_counts_goods_of_completed_orders_on_the_day_they_were_completed_in_vietnam() throws Exception {
        completed("2021-03-01T16:59:59Z", 1_000_000, 100_000);
        completed("2021-03-01T17:00:00Z", 500_000, 0);
        completed("2021-03-03T17:00:00Z", 9_000_000, 0);
        order("CANCELLED", null, 7_000_000, 0, "2021-03-02T03:00:00Z");
        order("SHIPPING", null, 7_000_000, 0, "2021-03-02T03:00:00Z");
        var body = text(revenue("from=2021-03-01&to=2021-03-03"));
        assertThat(JsonPath.<List<Integer>>read(body, "$.points[*].revenue")).containsExactly(900_000, 500_000, 0);
        assertThat(JsonPath.<Integer>read(body, "$.revenue")).isEqualTo(1_400_000);
        assertThat(JsonPath.<Integer>read(body, "$.orders")).isEqualTo(2);
    }

    @Test
    void months_without_a_sale_are_listed_too() throws Exception {
        completed("2021-01-20T03:00:00Z", 100, 0);
        completed("2021-03-05T03:00:00Z", 300, 0);
        var body = text(revenue("from=2021-01-15&to=2021-03-31&period=MONTH"));
        assertThat(JsonPath.<List<String>>read(body, "$.points[*].from"))
                .containsExactly("2021-01-01", "2021-02-01", "2021-03-01");
        assertThat(JsonPath.<List<Integer>>read(body, "$.points[*].revenue")).containsExactly(100, 0, 300);
    }

    @Test
    void years_are_added_up() throws Exception {
        completed("2019-12-31T17:00:00Z", 100, 0);
        completed("2020-06-01T03:00:00Z", 200, 0);
        var body = text(revenue("from=2019-05-01&to=2021-01-01&period=YEAR"));
        assertThat(JsonPath.<List<Integer>>read(body, "$.points[*].revenue")).containsExactly(0, 300, 0);
    }

    @ParameterizedTest
    @CsvSource({"from=2021-03-02&to=2021-03-01", "from=2021-03-02&to=2026-03-03", "from=x&to=2021-03-01"})
    void impossible_periods_are_refused(String query) throws Exception {
        assertThat(revenue(query).getStatus()).isEqualTo(400);
    }

    @Test
    void the_dashboard_shows_what_waits_for_someone() throws Exception {
        var before = text(call("/dashboard", "report:view"));
        order("PENDING", null, 1000, 0, Instant.now().toString());
        order("PROCESSING", null, 1000, 0, Instant.now().toString());
        completed(Instant.now().toString(), 5000, 0);
        var after = text(call("/dashboard", "report:view"));
        for (var path : List.of("$.queues.toConfirm", "$.queues.toShip")) {
            assertThat(number(after, path) - number(before, path)).isEqualTo(1);
        }
        assertThat(number(after, "$.ordersToday") - number(before, "$.ordersToday")).isEqualTo(3);
        assertThat(number(after, "$.revenueToday") - number(before, "$.revenueToday")).isEqualTo(5000);
        assertThat(number(after, "$.revenueThisMonth") - number(before, "$.revenueThisMonth")).isEqualTo(5000);
    }

    @Test
    void both_need_the_permission() throws Exception {
        assertThat(call("/dashboard", "order:read").getStatus()).isEqualTo(403);
        assertThat(call("/reports/revenue?from=2021-03-01&to=2021-03-01", "order:read").getStatus()).isEqualTo(403);
    }

    private void completed(String at, long subtotal, long discount) {
        order("COMPLETED", at, subtotal, discount, at);
    }

    private void order(String status, String completedAt, long subtotal, long discount, String createdAt) {
        var code = "DH" + UUID.randomUUID().toString().substring(0, 8);
        jdbc.update("""
                insert into orders (code, user_id, status, payment_method, payment_status, subtotal, discount,
                                    shipping_fee, total, ship_to, note, created_at, completed_at, version)
                values (?, ?, ?, 'COD', 'UNPAID', ?, ?, 30000, ?, '{"recipient": "A"}', '', ?, ?, 0)
                """, code, customer, status, subtotal, discount, subtotal - discount + 30_000, time(createdAt),
                completedAt == null ? null : time(completedAt));
        var brand = jdbc.queryForObject("insert into brand (name, slug, active) values ('B', ?, true) returning id",
                Long.class, code.toLowerCase(Locale.ROOT));
        var product = jdbc.queryForObject("insert into product (category_id, brand_id, name, slug, description, "
                + "warranty_months, warranty_policy, active, version, created_at) select id, ?, 'P', ?, '', 0, '', "
                + "false, 0, now() from category where slug = 'phu-kien' returning id", Long.class, brand,
                code.toLowerCase(Locale.ROOT));
        jdbc.update("""
                with v as (insert into product_variant (product_id, sku, name, specs, list_price, position, active,
                                                        coming_soon, search_text, version)
                           values (?, ?, '', '{}', 1000, 1, true, false, '', 0) returning id)
                insert into order_item (order_id, variant_id, sku, name, unit_price, quantity, warranty_months)
                select o.id, v.id, 'S', 'P', 1000, 1, 0 from v, orders o where o.code = ?
                """, product, code, code);
    }

    private static Timestamp time(String text) {
        return Timestamp.from(Instant.parse(text));
    }

    private MockHttpServletResponse revenue(String query) throws Exception {
        return call("/reports/revenue?" + query, "report:view");
    }

    private MockHttpServletResponse call(String path, String permission) throws Exception {
        return mvc.perform(get("/api/v1/admin" + path).with(jwt().authorities(new SimpleGrantedAuthority(permission))))
                .andReturn().getResponse();
    }

    private static int number(String body, String path) {
        return JsonPath.read(body, path);
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
