package com.buildpc.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.buildpc.builder.PartFixture;
import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.service.OrderCompleted;
import com.jayway.jsonpath.JsonPath;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class BusinessReportTest {

    private static final String MARCH = "?from=2018-03-01&to=2018-03-31";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired SalesLedger ledger;

    private PartFixture parts;
    private long an;
    private long binh;

    @BeforeEach
    void setUp() {
        parts = new PartFixture(jdbc);
        an = user("An");
        binh = user("Bình");
        complete(an, "2018-02-28T16:59:59Z", 9, 0);
        complete(an, "2018-02-28T17:00:00Z", 2, 100_000);
        complete(binh, "2018-03-31T16:59:59Z", 1, 0);
        complete(binh, "2018-03-31T17:00:00Z", 7, 0);
    }

    @Test
    void the_numbers_match_the_orders() throws Exception {
        var refunded = complete(binh, "2018-03-10T03:00:00Z", 1, 0);
        jdbc.update("insert into refund (order_id, amount, created_at, approved_by, approved_at) "
                + "select id, 400000, now(), 'a', now() from orders where code = ?", refunded);
        var report = text(call("/reports/business" + MARCH, "report:view"));
        assertThat(JsonPath.<Integer>read(report, "$.totals.orders")).isEqualTo(3);
        assertThat(JsonPath.<Integer>read(report, "$.totals.goods")).isEqualTo(4_000_000);
        assertThat(JsonPath.<Integer>read(report, "$.totals.discounts")).isEqualTo(100_000);
        assertThat(JsonPath.<Integer>read(report, "$.totals.refunds")).isEqualTo(400_000);
        assertThat(JsonPath.<Integer>read(report, "$.totals.shippingFees")).isEqualTo(90_000);
        assertThat(JsonPath.<Integer>read(report, "$.months[0].revenue")).isEqualTo(3_500_000);

        var direct = jdbc.queryForMap("select sum(i.quantity) as quantity, sum(i.unit_price * i.quantity - i.discount) "
                + "as revenue from order_item i join orders o on o.id = i.order_id where o.status = 'COMPLETED' and "
                + "(o.completed_at at time zone 'Asia/Ho_Chi_Minh')::date between '2018-03-01' and '2018-03-31'");
        assertThat(JsonPath.<Integer>read(report, "$.bestSellers[0].quantity").longValue())
                .isEqualTo(((Number) direct.get("quantity")).longValue()).isEqualTo(4);
        assertThat(JsonPath.<Integer>read(report, "$.bestSellers[0].revenue").longValue())
                .isEqualTo(((Number) direct.get("revenue")).longValue());
    }

    @Test
    void customers_are_new_once_and_ranked_by_what_they_paid() throws Exception {
        var report = text(call("/reports/business" + MARCH, "report:view"));
        assertThat(JsonPath.<Integer>read(report, "$.buyers.firstTime")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(report, "$.buyers.returning")).isEqualTo(1);
        assertThat(JsonPath.<List<String>>read(report, "$.topCustomers[*].name")).containsExactly("An", "Bình");
        assertThat(JsonPath.<Integer>read(report, "$.topCustomers[0].spent")).isEqualTo(1_900_000);
    }

    @Test
    void goods_that_have_not_moved_for_sixty_days_are_idle() throws Exception {
        moved(parts.cpu, 61);
        moved(parts.board, 61);
        moved(parts.board, 1);
        var report = text(call("/reports/business" + MARCH, "report:view"));
        assertThat(JsonPath.<List<String>>read(report, "$.idle[*].sku")).contains("CPU-" + parts.mark)
                .doesNotContain("BoardAM5-" + parts.mark);
    }

    @Test
    void the_files_can_be_opened() throws Exception {
        var excel = call("/reports/business.xlsx" + MARCH, "report:view");
        assertThat(excel.getStatus()).isEqualTo(200);
        assertThat(excel.getContentAsByteArray()).startsWith('P', 'K');
        var pdf = call("/reports/business.pdf" + MARCH, "report:view");
        try (var document = Loader.loadPDF(pdf.getContentAsByteArray())) {
            assertThat(new PDFTextStripper().getText(document)).contains("Báo cáo kinh doanh", "3.000.000", "Bình");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", ".xlsx", ".pdf"})
    void reports_need_the_permission_and_a_possible_period(String kind) throws Exception {
        assertThat(call("/reports/business" + kind + MARCH, "order:read").getStatus()).isEqualTo(403);
        assertThat(call("/reports/business" + kind + "?from=2018-03-02&to=2018-03-01", "report:view").getStatus())
                .isEqualTo(400);
    }

    private String complete(long user, String at, int quantity, long discount) {
        var code = "DH" + UUID.randomUUID().toString().substring(0, 8);
        var goods = quantity * 1_000_000L;
        jdbc.update("""
                insert into orders (code, user_id, status, payment_method, payment_status, subtotal, discount,
                                    shipping_fee, total, ship_to, note, created_at, completed_at, version)
                values (?, ?, 'COMPLETED', 'COD', 'PAID', ?, ?, 30000, ?, '{"recipient": "A"}', '', ?, ?, 0)
                """, code, user, goods, discount, goods - discount + 30_000, time(at), time(at));
        jdbc.update("insert into order_item (order_id, variant_id, sku, name, unit_price, quantity, warranty_months, "
                + "discount) select id, ?, 'S', 'P', 1000000, ?, 0, ? from orders where code = ?", parts.cpu, quantity,
                discount, code);
        ledger.add(new OrderCompleted(code, user, "0912345678", 0, Instant.parse(at), goods,
                List.of(new OrderLine(parts.cpu, "S", "P", 1_000_000L, quantity, discount, 0))));
        return code;
    }

    private void moved(long variant, int daysAgo) {
        var document = jdbc.queryForObject("insert into stock_document (type, status, warehouse_id, reason, "
                + "created_by, created_at, version) select 'STOCKTAKE', 'DRAFT', min(id), '', 'a', now(), 0 "
                + "from warehouse returning id", Long.class);
        jdbc.update("insert into stock_movement (warehouse_id, variant_id, document_id, quantity, before_qty, "
                + "after_qty, created_by, created_at) select min(id), ?, ?, 1, 0, 1, 'a', now() - make_interval(days "
                + "=> ?) from warehouse", variant, document, daysAgo);
    }

    private long user(String name) {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', ?, id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                UUID.randomUUID() + "@example.com", name);
    }

    private static Timestamp time(String text) {
        return Timestamp.from(Instant.parse(text));
    }

    private MockHttpServletResponse call(String path, String permission) throws Exception {
        return mvc.perform(get("/api/v1/admin" + path).with(jwt().authorities(new SimpleGrantedAuthority(permission))))
                .andReturn().getResponse();
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
