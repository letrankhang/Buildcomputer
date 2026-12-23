package com.buildpc.warranty;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import com.buildpc.IntegrationTest;
import com.buildpc.MutableClock;
import com.buildpc.builder.PartFixture;
import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.service.OrderCompleted;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@Import(WarrantyApiTest.Clocks.class)
@Transactional
class WarrantyApiTest {

    @TestConfiguration
    static class Clocks {

        @Bean
        @Primary
        MutableClock warrantyClock() {
            return new MutableClock();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired EntityManager entities;
    @Autowired MutableClock clock;
    @Autowired ApplicationEventPublisher events;

    private PartFixture parts;
    private long customer;
    private long staff;
    private long mouse;
    private String code;

    @BeforeEach
    void setUp() throws Exception {
        clock.reset();
        parts = new PartFixture(jdbc);
        jdbc.update("delete from shipping_rate");
        jdbc.update("insert into shipping_rate (province, fee) values ('HA_NOI', 30000)");
        jdbc.update("update product set warranty_months = 24 where id = (select product_id from product_variant "
                + "where id = ?)", parts.cpu);
        mouse = parts.part("phu-kien", "Mouse", "{}", 5);
        customer = user("CUSTOMER");
        staff = user("ADMIN");
        code = completedOrder();
    }

    @Test
    void every_serial_has_its_own_warranty() throws Exception {
        var items = items(customer);
        assertThat(JsonPath.<List<String>>read(items, "$[*].serial")).containsExactlyInAnyOrder("CPU-1", "CPU-2");
        assertThat(JsonPath.<List<String>>read(items, "$[?(@.serial == 'CPU-1')].warrantyUntil"))
                .containsExactly("2032-01-01");
        assertThat(JsonPath.<List<Integer>>read(items, "$[?(!@.serial)].quantity")).containsExactly(3);
        assertThat(JsonPath.<List<Boolean>>read(items, "$[?(!@.serial)].underWarranty")).containsExactly(false);
        assertThat(items(user("CUSTOMER"))).isEqualTo("[]");
    }

    @ParameterizedTest
    @CsvSource({"15,201", "16,409"})
    void goods_can_be_returned_for_fifteen_days(int days, int status) throws Exception {
        clock.advance(Duration.ofDays(days));
        assertThat(open(customer, item("CPU-1"), "RETURN", 1).getStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @CsvSource({"2032-01-01,201", "2032-01-02,409"})
    void the_last_day_of_the_warranty_counts(String day, int status) throws Exception {
        clock.advance(Duration.between(MutableClock.START, Instant.parse(day + "T10:00:00Z")));
        assertThat(open(customer, item("CPU-1"), "WARRANTY", 1).getStatus()).isEqualTo(status);
    }

    @Test
    void a_replacement_inherits_the_rest_of_the_warranty_and_the_history() throws Exception {
        var first = opened("CPU-1", "WARRANTY", 1);
        assertThat(open(customer, item("CPU-1"), "RETURN", 1).getStatus()).isEqualTo(409);
        step(first, "accept", null, 204);
        step(first, "logs", Map.of("note", "Không lên nguồn"), 204);
        clock.advance(Duration.ofDays(100));
        step(first, "exchange", Map.of("resellable", false), 400);
        step(first, "exchange", Map.of("resellable", false, "newSerial", "cpu-9"), 204);
        var items = items(customer);
        assertThat(JsonPath.<List<String>>read(items, "$[*].serial")).containsExactlyInAnyOrder("CPU-2", "CPU-9");
        assertThat(JsonPath.<List<String>>read(items, "$[?(@.serial == 'CPU-9')].warrantyUntil"))
                .containsExactly("2032-01-01");
        assertThat(onHand(parts.cpu)).isEqualTo(2);
        var second = opened("CPU-9", "WARRANTY", 1);
        var seen = desk("GET", "/warranty-tickets/" + second, null);
        assertThat(JsonPath.<List<Integer>>read(text(seen), "$.earlier[*].id")).containsExactly(first);
        var order = text(desk("GET", "/orders/" + code, null));
        assertThat(JsonPath.<List<String>>read(order, "$.goods[*].serials[*]")).contains("CPU-9", "CPU-2")
                .doesNotContain("CPU-1");
    }

    @Test
    void the_faulty_product_cannot_be_handed_out_again() throws Exception {
        var ticket = opened("CPU-1", "WARRANTY", 1);
        step(ticket, "accept", null, 204);
        step(ticket, "exchange", Map.of("resellable", false, "newSerial", "CPU-1"), 409);
    }

    @Test
    void parts_of_a_ready_made_computer_have_their_own_warranty() throws Exception {
        var document = jdbc.queryForObject("select document_id from warranty_item where order_code = ? limit 1",
                Long.class, code);
        var computer = new OrderLine(parts.board, "PC", "PC", 9_000_000L, 1, 0L, 36);
        events.publishEvent(new OrderCompleted("DHPC", customer, "1", document, clock.instant(), 1L, List.of(computer)));
        assertThat(jdbc.queryForList("select warranty_until::text from warranty_item where order_code = 'DHPC' "
                + "and serial is not null and unit_paid is null", String.class)).containsExactly("2032-01-01",
                "2032-01-01");
    }

    @ParameterizedTest
    @CsvSource({"true,4", "false,3"})
    void only_good_products_go_back_on_sale(boolean resellable, int left) throws Exception {
        var ticket = opened("CPU-1", "RETURN", 1);
        step(ticket, "accept", null, 204);
        step(ticket, "refund", Map.of("amount", 1), 409);
        step(ticket, "take-back", Map.of("resellable", resellable), 204);
        step(ticket, "take-back", Map.of("resellable", resellable), 409);
        step(ticket, "reject", Map.of("note", "x"), 409);
        assertThat(onHand(parts.cpu)).isEqualTo(left);
        assertThat(items(customer)).doesNotContain("CPU-1");
        assertThat(jdbc.queryForObject("select sum(quantity) from stock_movement where variant_id = ?", Integer.class,
                parts.cpu)).isEqualTo(left - 5);
    }

    @Test
    void money_goes_back_in_parts_and_leaves_the_revenue() throws Exception {
        var ticket = opened(null, "RETURN", 2);
        step(ticket, "accept", null, 204);
        step(ticket, "take-back", Map.of("resellable", true), 204);
        assertThat(JsonPath.<List<Integer>>read(items(customer), "$[?(!@.serial)].quantity")).containsExactly(1);
        step(ticket, "refund", Map.of("amount", 2_000_001), 400);
        step(ticket, "refund", Map.of("amount", 2_000_000), 204);
        var before = revenue();
        int refund = JsonPath.read(text(desk("GET", "/orders/" + code, null)), "$.refunds[0].id");
        var approved = text(desk("POST", "/orders/" + code + "/refunds/" + refund + "/approve", null));
        assertThat(JsonPath.<String>read(approved, "$.order.paymentStatus")).isEqualTo("PARTLY_REFUNDED");
        assertThat(before - revenue()).isEqualTo(2_000_000);
        var mine = text(call(customer, "GET", "/warranty-tickets/" + ticket, null));
        assertThat(JsonPath.<String>read(mine, "$.result")).isEqualTo("Hoàn tiền 2.000.000đ");
    }

    @Test
    void customers_see_their_own_tickets_and_the_reason_but_not_the_staff_notes() throws Exception {
        var ticket = opened("CPU-2", "WARRANTY", 1);
        step(ticket, "accept", null, 204);
        step(ticket, "logs", Map.of("note", "Ghi chú nội bộ"), 204);
        step(ticket, "reject", Map.of("note", "Máy bị vào nước"), 204);
        step(ticket, "accept", null, 409);
        var mine = text(call(customer, "GET", "/warranty-tickets/" + ticket, null));
        assertThat(mine).contains("Máy bị vào nước").doesNotContain("Ghi chú nội bộ").doesNotContain("@example.com");
        var stranger = user("CUSTOMER");
        assertThat(call(stranger, "GET", "/warranty-tickets/" + ticket, null).getStatus()).isEqualTo(404);
        assertThat(open(stranger, item("CPU-1"), "WARRANTY", 1).getStatus()).isEqualTo(404);
        assertThat(photo(stranger, ticket).getStatus()).isEqualTo(404);
        assertThat(photo(customer, ticket).getStatus()).isEqualTo(409);
        assertThat(open(customer, item("CPU-2"), "WARRANTY", 1).getStatus()).isEqualTo(201);
    }

    @ParameterizedTest
    @CsvSource({"cpu-1,1", "0912 345 678,3", "CODE,3", "NOTHING,0"})
    void staff_find_goods_by_serial_order_and_phone(String text, int found) throws Exception {
        jdbc.update("update warranty_item set phone = '1' where order_code <> ?", code);
        var items = text(desk("GET", "/warranty-items?q=" + text.replace("CODE", code), null));
        assertThat(JsonPath.<List<Object>>read(items, "$")).hasSize(found);
    }

    @ParameterizedTest
    @CsvSource({"accept,stock:write", "reject,warranty:read", "exchange,warranty:process", "take-back,warranty:process",
        "refund,stock:write"})
    void each_step_needs_its_permission(String step, String permission) throws Exception {
        var body = Map.of("note", "x", "amount", 1, "resellable", true);
        assertThat(call(staff, "POST", "/admin/warranty-tickets/1/" + step, body, permission).getStatus())
                .isEqualTo(403);
    }

    private String completedOrder() throws Exception {
        var address = jdbc.queryForObject("insert into user_address (user_id, recipient, phone, province, ward, "
                + "street, is_default) values (?, 'Lê An', '0912345678', 'HA_NOI', 'P', '1', false) returning id",
                Long.class, customer);
        var lines = List.of(Map.of("variantId", parts.cpu, "quantity", 2), Map.of("variantId", mouse, "quantity", 3));
        var placing = request(HttpMethod.POST, "/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", UUID.randomUUID())
                .with(jwt().jwt(token -> token.subject(String.valueOf(customer))))
                .content(json.writeValueAsString(Map.of("addressId", address, "paymentMethod", "COD", "note", "",
                        "lines", lines, "expectedTotal", 5_030_000)));
        var placed = mvc.perform(placing).andReturn().getResponse();
        assertThat(placed.getStatus()).as(text(placed)).isEqualTo(201);
        String order = JsonPath.read(text(placed), "$.code");
        var steps = Map.of("ship", Map.of("tracking", Map.of("carrier", "GHN", "trackingCode", "VD-1"), "serials",
                Map.of(parts.cpu, List.of("CPU-1", "CPU-2"))), "payment", Map.of("note", ""));
        for (var step : List.of("confirm", "ship", "payment", "complete")) {
            var done = desk("POST", "/orders/" + order + "/" + step, steps.get(step));
            assertThat(done.getStatus()).as(text(done)).isEqualTo(200);
        }
        return order;
    }

    private String items(long user) throws Exception {
        return text(call(user, "GET", "/warranty-items?order=" + code, null));
    }

    private int item(String serial) {
        return jdbc.queryForObject("select id from warranty_item where order_code = ? and active "
                + "and serial is not distinct from ?", Integer.class, code, serial);
    }

    private int opened(String serial, String kind, int quantity) throws Exception {
        var response = open(customer, item(serial), kind, quantity);
        assertThat(response.getStatus()).as(text(response)).isEqualTo(201);
        return JsonPath.read(text(response), "$.summary.id");
    }

    private MockHttpServletResponse open(long user, int item, String kind, int quantity) throws Exception {
        var body = new HashMap<String, Object>(Map.of("itemId", item, "kind", kind, "quantity", quantity,
                "description", "Máy không lên hình"));
        if (kind.equals("RETURN")) {
            body.put("cause", "DEFECT");
        }
        return call(user, "POST", "/warranty-tickets", body);
    }

    private MockHttpServletResponse photo(long user, int ticket) throws Exception {
        return mvc.perform(multipart("/api/v1/warranty-tickets/" + ticket + "/photos")
                .file(new MockMultipartFile("file", new byte[] {1}))
                .with(jwt().jwt(token -> token.subject(String.valueOf(user))))).andReturn().getResponse();
    }

    private void step(int ticket, String step, Object body, int status) throws Exception {
        var response = desk("POST", "/warranty-tickets/" + ticket + "/" + step, body);
        assertThat(response.getStatus()).as(step + ": " + text(response)).isEqualTo(status);
    }

    private int revenue() throws Exception {
        return JsonPath.read(text(desk("GET", "/dashboard", null)), "$.revenueToday");
    }

    private int onHand(long variant) {
        return jdbc.queryForObject("select on_hand from stock where variant_id = ?", Integer.class, variant);
    }

    private MockHttpServletResponse desk(String method, String path, Object body) throws Exception {
        var response = call(staff, method, "/admin" + path, body, "warranty:read", "warranty:process", "stock:write",
                "order:read", "order:process", "payment:confirm", "refund:approve", "report:view");
        entities.flush();
        entities.clear();
        return response;
    }

    private MockHttpServletResponse call(long user, String method, String path, Object body, String... permissions)
            throws Exception {
        var granted = Stream.of(permissions).map(SimpleGrantedAuthority::new).toArray(GrantedAuthority[]::new);
        var call = request(HttpMethod.valueOf(method), "/api/v1" + path)
                .with(jwt().jwt(token -> token.subject(String.valueOf(user))).authorities(granted));
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(call).andReturn().getResponse();
    }

    private long user(String role) {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = ? returning id", Long.class,
                UUID.randomUUID() + "@example.com", role);
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
