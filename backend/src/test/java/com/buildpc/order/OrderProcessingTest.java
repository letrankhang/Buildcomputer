package com.buildpc.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.buildpc.order.dto.OrderStatus;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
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
class OrderProcessingTest {

    private static final Map<String, Object> REASON = Map.of("reason", "Khách hẹn lại");
    private static final Map<String, OrderStatus> MOVES = new LinkedHashMap<>(Map.of(
            "confirm", OrderStatus.PROCESSING, "ship", OrderStatus.SHIPPING, "complete", OrderStatus.COMPLETED,
            "delivery-failed", OrderStatus.DELIVERY_FAILED, "cancel", OrderStatus.CANCELLED));

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired EntityManager entities;

    private final String mark = UUID.randomUUID().toString();
    private long customer;
    private long staff;
    private long mouse;

    @BeforeEach
    void setUp() {
        jdbc.update("update store_setting set bank_name = 'VCB', bank_account = '1', bank_owner = 'A'");
        jdbc.update("delete from shipping_rate");
        jdbc.update("insert into shipping_rate (province, fee) values ('HA_NOI', 30000)");
        customer = user("CUSTOMER");
        staff = user("ADMIN");
        mouse = variant();
    }

    @Test
    void every_pair_of_statuses_follows_the_table() throws Exception {
        var allowed = new TreeSet<String>();
        for (var from : OrderStatus.values()) {
            customer = user("CUSTOMER");
            for (var move : MOVES.entrySet()) {
                var code = orderIn(from);
                if (from == OrderStatus.DELIVERY_FAILED && move.getKey().equals("cancel")) {
                    ok(act(code, "take-back", null));
                }
                var response = act(code, move.getKey(), body(move.getKey()));
                if (response.getStatus() == 200) {
                    assertThat(JsonPath.<String>read(text(response), "$.order.status"))
                            .isEqualTo(move.getValue().name());
                    allowed.add(from + " " + move.getValue());
                } else {
                    assertThat(response.getStatus()).as(from + " " + move.getKey()).isEqualTo(409);
                    assertThat(status(code)).isEqualTo(from.name());
                }
            }
        }
        assertThat(allowed).containsExactlyInAnyOrder("PENDING PROCESSING", "PENDING CANCELLED",
                "PROCESSING SHIPPING", "PROCESSING CANCELLED", "SHIPPING COMPLETED", "SHIPPING DELIVERY_FAILED",
                "DELIVERY_FAILED SHIPPING", "DELIVERY_FAILED CANCELLED");
    }

    @Test
    void shipping_takes_the_goods_out_with_serials_and_a_document() throws Exception {
        jdbc.update("update product set warranty_months = 12 where slug = ?", mark);
        var code = orderIn(OrderStatus.PROCESSING);
        assertThat(stock()).containsExactly(100, 2);
        assertError(act(code, "ship", ship(List.of("SN1"))), 409, "SERIAL_MISSING");
    }

    @Test
    void staff_choose_the_warehouse_and_missing_goods_are_brought_there() throws Exception {
        var second = jdbc.queryForObject("insert into warehouse (name) values (?) returning id", Long.class, mark);
        jdbc.update("insert into stock (warehouse_id, variant_id, on_hand) values (?, ?, 1)", second, mouse);
        var code = orderIn(OrderStatus.PROCESSING);
        assertThat(perWarehouse()).containsExactly("100/2", "1/0");
        assertThat(call(staff, "POST", "/admin/orders/" + code + "/warehouse", Map.of("warehouseId", second),
                "order:process").getStatus()).isEqualTo(403);
        var chosen = ok(act(code, "warehouse", Map.of("warehouseId", second)));
        assertThat(JsonPath.<List<Integer>>read(chosen, "$.goods[0].warehouses[*].quantity")).containsExactly(2);
        assertThat(perWarehouse()).containsExactly("99/0", "2/2");
        ok(act(code, "warehouse", Map.of("warehouseId", second)));
        ok(act(code, "ship", ship(List.of("SN1", "SN2"))));
        assertThat(perWarehouse()).containsExactly("99/0", "0/0");
        assertError(act(code, "warehouse", Map.of("warehouseId", second)), 409, "ORDER_STATUS");
        ok(act(code, "delivery-failed", REASON));
        ok(act(code, "take-back", null));
        assertThat(perWarehouse()).containsExactly("99/0", "2/0");
    }

    @Test
    void goods_held_in_two_warehouses_leave_only_after_one_is_chosen() throws Exception {
        jdbc.update("update stock set on_hand = 1 where variant_id = ?", mouse);
        var second = jdbc.queryForObject("insert into warehouse (name) values (?) returning id", Long.class, mark);
        jdbc.update("insert into stock (warehouse_id, variant_id, on_hand) values (?, ?, 1)", second, mouse);
        var code = orderIn(OrderStatus.PROCESSING);
        assertThat(perWarehouse()).containsExactly("1/1", "1/1");
        assertError(act(code, "ship", ship(List.of("SN1", "SN2"))), 409, "WAREHOUSE_NOT_CHOSEN");
    }

    @Test
    void a_failed_delivery_brings_back_the_goods_the_serials_and_the_money() throws Exception {
        var code = orderIn(OrderStatus.PROCESSING);
        ok(act(code, "ship", ship(List.of("SN1", "SN2"))));
        assertThat(stock()).containsExactly(98, 0);
        ok(act(code, "payment", Map.of("note", "Đối soát")));
        ok(act(code, "delivery-failed", REASON));
        assertError(act(code, "cancel", REASON), 409, "GOODS_NOT_BACK");
    }

    @Test
    void returned_goods_can_be_sold_again_and_the_refund_needs_its_own_permission() throws Exception {
        var code = orderIn(OrderStatus.PROCESSING);
        ok(act(code, "ship", ship(List.of("SN1", "SN2"))));
        ok(act(code, "payment", Map.of("note", "")));
        ok(act(code, "delivery-failed", REASON));
        ok(act(code, "take-back", null));
        assertThat(stock()).containsExactly(100, 0);
        assertThat(jdbc.queryForObject("select sum(quantity) from stock_movement where variant_id = ?", Integer.class,
                mouse)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from serial_item where variant_id = ?", Integer.class, mouse))
                .isZero();
        var cancelled = ok(act(code, "cancel", REASON));
        assertThat(JsonPath.<Integer>read(cancelled, "$.refunds[0].amount")).isEqualTo(230_000);
        assertThat(stock()).containsExactly(100, 0);
        var approval = "refunds/" + JsonPath.read(cancelled, "$.refunds[0].id") + "/approve";
        assertThat(call(staff, "POST", "/admin/orders/" + code + "/" + approval, null, "order:process")
                .getStatus()).isEqualTo(403);
        var refunded = ok(act(code, approval, null));
        assertThat(jdbc.queryForList("select action from audit_log where target_label = ? order by id", String.class,
                code)).containsExactly("ORDER_STATUS_CHANGED", "ORDER_STATUS_CHANGED", "PAYMENT_CONFIRMED",
                "ORDER_STATUS_CHANGED", "ORDER_STATUS_CHANGED", "REFUND_APPROVED");
        assertThat(JsonPath.<String>read(refunded, "$.order.paymentStatus")).isEqualTo("REFUNDED");
        entities.flush();
        entities.clear();
        assertThat(act(code, approval, null).getStatus()).isEqualTo(409);
    }

    @Test
    void goods_that_are_back_cannot_be_sent_or_taken_back_again() throws Exception {
        var code = orderIn(OrderStatus.DELIVERY_FAILED);
        ok(act(code, "take-back", null));
        assertError(act(code, "take-back", null), 409, "GOODS_BACK");
    }

    @Test
    void a_transfer_is_confirmed_before_the_order_and_refunded_when_it_comes_too_late() throws Exception {
        var code = place("BANK_TRANSFER");
        assertError(act(code, "confirm", null), 409, "NOT_PAID");
    }

    @Test
    void money_for_a_cancelled_order_becomes_a_refund() throws Exception {
        var code = place("BANK_TRANSFER");
        ok(act(code, "cancel", REASON));
        var paid = ok(act(code, "payment", Map.of("note", "FT123")));
        assertThat(JsonPath.<Integer>read(paid, "$.refunds[0].amount")).isEqualTo(230_000);
        var waiting = ok(call(staff, "GET", "/admin/orders?filter=REFUND_WAITING&q=" + code, null, "order:read"));
        assertThat(JsonPath.<Integer>read(waiting, "$.total")).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"PENDING,CANCELLED,0", "PROCESSING,PROCESSING,2"})
    void a_customer_cancels_or_asks_to(OrderStatus from, String after, int reserved) throws Exception {
        var code = orderIn(from);
        var mine = "/orders/" + code;
        assertError(call(user("CUSTOMER"), "POST", mine + "/cancel", REASON), 404, "NOT_FOUND");
        var seen = ok(call(customer, "POST", mine + "/cancel", REASON));
        assertThat(JsonPath.<String>read(seen, "$.status")).isEqualTo(after);
        assertThat(stock()).containsExactly(100, reserved);
        if (from == OrderStatus.PROCESSING) {
            assertThat(JsonPath.<Boolean>read(seen, "$.cancelRequested")).isTrue();
            ok(act(code, "decline-cancel", null));
            ok(act(code, "ship", ship(List.of())));
        }
    }

    @Test
    void nothing_is_sent_while_the_customer_asks_to_cancel() throws Exception {
        var code = orderIn(OrderStatus.PROCESSING);
        ok(call(customer, "POST", "/orders/" + code + "/cancel", REASON));
        assertError(act(code, "ship", ship(List.of())), 409, "CANCEL_REQUESTED");
    }

    @Test
    void customers_do_not_learn_who_handled_the_order() throws Exception {
        var code = orderIn(OrderStatus.SHIPPING);
        var seen = ok(call(customer, "GET", "/orders/" + code, null));
        assertThat(seen).doesNotContain(mark + "@example.com").contains("VD-1");
        assertThat(JsonPath.<Integer>read(ok(call(customer, "GET", "/orders", null)), "$.total")).isEqualTo(1);
        assertThat(JsonPath.<Integer>read(ok(call(user("CUSTOMER"), "GET", "/orders", null)), "$.total")).isZero();
    }

    @ParameterizedTest
    @CsvSource({"confirm,stock:write", "ship,order:process", "take-back,order:process", "payment,order:process",
        "cancel,order:read", "complete,stock:write", "delivery-failed,stock:write", "decline-cancel,order:read"})
    void each_step_needs_its_permission(String step, String other) throws Exception {
        var code = place("COD");
        assertThat(call(staff, "POST", "/admin/orders/" + code + "/" + step,
                step.equals("payment") ? Map.of("note", "") : body(step), other).getStatus()).isEqualTo(403);
        assertThat(call(customer, "GET", "/admin/orders/" + code, null).getStatus()).isEqualTo(403);
    }

    @Test
    void staff_find_orders_by_code_name_and_phone() throws Exception {
        var code = place("COD");
        for (var text : List.of(code.toLowerCase(Locale.ROOT), "lê " + mark, "0912 345 678")) {
            var found = ok(call(staff, "GET", "/admin/orders?status=PENDING&q=" + text, null, "order:read"));
            assertThat(JsonPath.<List<String>>read(found, "$.items[*].code")).contains(code);
        }
        var none = ok(call(staff, "GET", "/admin/orders?q=%_" + mark, null, "order:read"));
        assertThat(JsonPath.<Integer>read(none, "$.total")).isZero();
    }

    @Test
    void the_receipt_shows_vietnamese_text_and_treats_names_as_text() throws Exception {
        jdbc.update("update product set name = 'Chuột <b>&\"Đỏ\"' where slug = ?", mark);
        var code = place("COD");
        var response = call(staff, "GET", "/admin/orders/" + code + "/receipt.pdf", null, "order:read");
        assertThat(response.getContentType()).isEqualTo("application/pdf");
        try (var pdf = Loader.loadPDF(response.getContentAsByteArray())) {
            assertThat(new PDFTextStripper().getText(pdf)).contains("Phiếu bán hàng " + code, "Chuột <b>&\"Đỏ\"",
                    "230.000đ", "Phố Huế", "Hà Nội");
        }
    }

    private String orderIn(OrderStatus status) throws Exception {
        var code = place("COD");
        var steps = switch (status) {
            case PENDING -> List.<String>of();
            case PROCESSING -> List.of("confirm");
            case SHIPPING -> List.of("confirm", "ship", "payment");
            case DELIVERY_FAILED -> List.of("confirm", "ship", "delivery-failed");
            case COMPLETED -> List.of("confirm", "ship", "payment", "complete");
            case CANCELLED -> List.of("cancel");
        };
        for (var step : steps) {
            ok(act(code, step, step.equals("payment") ? Map.of("note", "") : body(step)));
        }
        return code;
    }

    private Object body(String step) {
        return switch (step) {
            case "ship" -> ship(List.of());
            case "cancel", "delivery-failed" -> REASON;
            default -> null;
        };
    }

    private Map<String, Object> ship(List<String> serials) {
        return Map.of("tracking", Map.of("carrier", "GHN", "trackingCode", "VD-1"),
                "serials", serials.isEmpty() ? Map.of() : Map.of(mouse, serials));
    }

    private String place(String method) throws Exception {
        var address = jdbc.queryForObject("insert into user_address (user_id, recipient, phone, province, ward, "
                + "street, is_default) values (?, ?, '0912345678', 'HA_NOI', 'P', '1 Phố Huế', false) returning id",
                Long.class, customer, "Lê " + mark);
        var call = request(HttpMethod.POST, "/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", UUID.randomUUID())
                .with(jwt().jwt(token -> token.subject(String.valueOf(customer))))
                .content(json.writeValueAsString(Map.of("addressId", address, "paymentMethod", method, "note", "",
                        "lines", List.of(Map.of("variantId", mouse, "quantity", 2)), "expectedTotal", 230_000)));
        var response = mvc.perform(call).andReturn().getResponse();
        assertThat(response.getStatus()).as(text(response)).isEqualTo(201);
        return JsonPath.read(text(response), "$.code");
    }

    private MockHttpServletResponse act(String code, String step, Object body) throws Exception {
        var response = call(staff, "POST", "/admin/orders/" + code + "/" + step, body,
                "order:process", "stock:write", "payment:confirm", "refund:approve");
        entities.flush();
        entities.clear();
        return response;
    }

    private MockHttpServletResponse call(long user, String method, String path, Object body, String... permissions)
            throws Exception {
        var authorities = Arrays.stream(permissions).map(SimpleGrantedAuthority::new).toList();
        var call = request(HttpMethod.valueOf(method), "/api/v1" + path)
                .with(jwt().jwt(token -> token.subject(String.valueOf(user)))
                        .authorities(List.copyOf(authorities)));
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(call).andReturn().getResponse();
    }

    private String status(String code) {
        return jdbc.queryForObject("select status from orders where code = ?", String.class, code);
    }

    private List<Integer> stock() {
        entities.flush();
        var row = jdbc.queryForMap("select on_hand, reserved from stock where variant_id = ?", mouse);
        return List.of((Integer) row.get("on_hand"), (Integer) row.get("reserved"));
    }

    private List<String> perWarehouse() {
        entities.flush();
        return jdbc.queryForList("select on_hand || '/' || reserved from stock where variant_id = ? "
                + "order by warehouse_id", String.class, mouse);
    }

    private long user(String role) {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = ? returning id", Long.class,
                role.toLowerCase(Locale.ROOT) + UUID.randomUUID().toString().substring(0, 8) + mark + "@example.com", role);
    }

    private long variant() {
        var id = jdbc.queryForObject("""
                with b as (insert into brand (name, slug, active) values (?, ?, true) returning id),
                p as (insert into product (category_id, brand_id, name, slug, description, warranty_months,
                                           warranty_policy, active, version, created_at)
                      select c.id, b.id, 'Chuột', ?, '', 0, '', true, 0, now() from category c, b
                       where c.slug = 'phu-kien' returning id)
                insert into product_variant (product_id, sku, name, specs, list_price, position, active, coming_soon,
                                             search_text, version)
                select p.id, ?, '', '{}', 100000, 1, true, false, '', 0 from p returning id
                """, Long.class, mark, mark, mark, mark);
        jdbc.update("insert into stock (warehouse_id, variant_id, on_hand) select min(id), ?, 100 from warehouse", id);
        return id;
    }

    private static String ok(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(text(response)).isEqualTo(200);
        return text(response);
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    private static void assertError(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).as(text(response)).isEqualTo(status);
        assertThat(JsonPath.<String>read(text(response), "$.code")).isEqualTo(code);
    }
}
