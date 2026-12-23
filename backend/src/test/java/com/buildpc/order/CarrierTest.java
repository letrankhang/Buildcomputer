package com.buildpc.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.buildpc.builder.PartFixture;
import com.buildpc.common.outbox.OutboxWorker;
import com.buildpc.shipping.client.FakeCarrier;
import com.buildpc.shipping.dto.ParcelStatus;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@TestPropertySource(properties = "shipping.fake=true")
class CarrierTest {

    private static final Map<String, Object> CONNECTED = Map.of("provider", "fake", "serials", Map.of());

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired FakeCarrier carrier;
    @Autowired OutboxWorker outbox;

    private PartFixture parts;
    private long customer;

    @BeforeEach
    void setUp() {
        jdbc.update("delete from outbox_event");
        jdbc.update("delete from shipping_rate");
        jdbc.update("insert into shipping_rate (province, fee) values ('HA_NOI', 30000)");
        parts = new PartFixture(jdbc);
        customer = user();
    }

    @AfterEach
    void tearDown() {
        // Why: only this throwaway database may forget this history; triggers guard every real one.
        jdbc.execute("set session_replication_role = replica; truncate stock_movement, audit_log; "
                + "set session_replication_role = origin");
        for (var table : List.of("outbox_event", "shipment_event", "shipment", "stock_reservation", "open_sale",
                "refund", "payment", "order_item", "order_status_history", "orders",
                "stock_document_line", "stock_document", "idempotency_key", "user_address", "shipping_rate")) {
            jdbc.update("delete from " + table);
        }
        jdbc.update("delete from app_user where id = ?", customer);
        jdbc.update("delete from stock where variant_id in (select id from product_variant where sku like ?)",
                "%" + parts.mark);
        jdbc.update("delete from product_variant where sku like ?", "%" + parts.mark);
        jdbc.update("delete from product where slug like ?", "%" + parts.mark);
        jdbc.update("delete from brand where slug = ?", parts.mark);
    }

    @Test
    void the_carrier_gives_the_tracking_code_and_the_customer_sees_the_journey() throws Exception {
        var code = shipped("0912345678", CONNECTED);
        assertThat(JsonPath.<Map<String, Object>>read(staff(code), "$.order.shipment"))
                .doesNotContainKey("trackingCode");
        outbox.runOnce();
        String tracking = JsonPath.read(staff(code), "$.order.shipment.trackingCode");
        assertThat(tracking).startsWith("THU");

        var first = carrier.report(tracking, ParcelStatus.PICKED_UP, "Kho Hà Nội");
        for (var i = 0; i < 2; i++) {
            assertThat(webhook(first, carrier.sign(first)).getStatus()).isEqualTo(204);
        }
        var second = carrier.report(tracking, ParcelStatus.FAILED, "Hoàn Kiếm");
        webhook(second, carrier.sign(second));
        var mine = text(call(customer, "GET", "/orders/" + code, null));
        assertThat(JsonPath.<List<String>>read(mine, "$.shipment.journey[*].status"))
                .containsExactly("FAILED", "PICKED_UP");
        assertThat(JsonPath.<String>read(mine, "$.status")).isEqualTo("SHIPPING");
    }

    @Test
    void a_report_with_a_wrong_signature_is_refused() throws Exception {
        var body = carrier.report("THU1", ParcelStatus.DELIVERED, "");
        assertThat(webhook(body, carrier.sign(new byte[] {1})).getStatus()).isEqualTo(400);
        assertThat(webhook(body, "").getStatus()).isEqualTo(400);
        assertThat(jdbc.queryForObject("select count(*) from shipment_event", Integer.class)).isZero();
    }

    @Test
    void the_code_can_be_entered_by_hand_when_the_carrier_fails() throws Exception {
        var code = shipped(FakeCarrier.REFUSED_PHONE, CONNECTED);
        outbox.runOnce();
        assertThat(JsonPath.<String>read(staff(code), "$.shipmentFailure")).contains("Số điện thoại");
        assertThat(admin(code, "parcel", null).getStatus()).isEqualTo(200);
        outbox.runOnce();
        assertThat(JsonPath.<String>read(staff(code), "$.shipmentFailure")).contains("Số điện thoại");

        var typed = Map.of("carrier", "GHN", "trackingCode", " VD-7 ");
        var saved = text(admin(code, "tracking", typed));
        assertThat(JsonPath.<String>read(saved, "$.order.shipment.trackingCode")).isEqualTo("VD-7");
        assertThat(JsonPath.<String>read(saved, "$.order.shipment.carrier")).isEqualTo("GHN");
        assertThat(JsonPath.<Map<String, Object>>read(saved, "$")).doesNotContainKey("shipmentFailure");
        assertThat(admin(code, "tracking", typed).getStatus()).isEqualTo(409);
        assertThat(admin(code, "parcel", null).getStatus()).isEqualTo(409);
    }

    @Test
    void a_code_entered_by_hand_is_not_replaced_by_a_late_answer() throws Exception {
        var code = shipped("0912345678", CONNECTED);
        admin(code, "tracking", Map.of("carrier", "GHN", "trackingCode", "VD-8"));
        outbox.runOnce();
        assertThat(JsonPath.<String>read(staff(code), "$.order.shipment.trackingCode")).isEqualTo("VD-8");
    }

    @Test
    void a_shipment_needs_exactly_one_way_to_get_its_code() throws Exception {
        var code = confirmed("0912345678");
        assertThat(admin(code, "ship", Map.of("serials", Map.of())).getStatus()).isEqualTo(409);
        assertThat(admin(code, "ship", Map.of("provider", "none", "serials", Map.of())).getStatus()).isEqualTo(404);
        for (var step : List.of("parcel", "tracking")) {
            assertThat(call(customer, "POST", "/admin/orders/" + code + "/" + step,
                    Map.of("carrier", "A", "trackingCode", "B"), "order:process").getStatus()).isEqualTo(403);
        }
    }

    @Test
    void the_fake_carrier_does_not_start_on_a_real_site() {
        var runner = new ApplicationContextRunner().withUserConfiguration(FakeCarrier.class)
                .withBean(JsonMapper.class, JsonMapper::new).withBean(Clock.class, Clock::systemUTC)
                .withPropertyValues("shipping.fake=true", "orders.site-url=https://shop.example");
        runner.run(context -> assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("FIX"));
        runner.withPropertyValues("orders.site-url=http://localhost", "spring.profiles.active=prod")
                .run(context -> assertThat(context).hasFailed());
        runner.withPropertyValues("orders.site-url=http://localhost").run(context -> assertThat(context).hasNotFailed());
    }

    private String shipped(String phone, Map<String, Object> request) throws Exception {
        var code = confirmed(phone);
        text(admin(code, "ship", request));
        return code;
    }

    private String confirmed(String phone) throws Exception {
        var address = jdbc.queryForObject("insert into user_address (user_id, recipient, phone, province, ward, "
                + "street, is_default) values (?, 'An', ?, 'HA_NOI', 'P', '1 Phố Huế', false) returning id",
                Long.class, customer, phone);
        var placed = mvc.perform(request(HttpMethod.POST, "/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", UUID.randomUUID())
                .with(jwt().jwt(token -> token.subject(String.valueOf(customer))))
                .content(json.writeValueAsString(Map.of("addressId", address, "paymentMethod", "COD", "note", "",
                        "lines", List.of(Map.of("variantId", parts.cpu, "quantity", 1)),
                        "expectedTotal", 1_030_000)))).andReturn().getResponse();
        assertThat(placed.getStatus()).as(placed.getContentAsString(StandardCharsets.UTF_8)).isEqualTo(201);
        String code = JsonPath.read(placed.getContentAsString(StandardCharsets.UTF_8), "$.code");
        text(admin(code, "confirm", null));
        return code;
    }

    private String staff(String code) throws Exception {
        return text(call(customer, "GET", "/admin/orders/" + code, null, "order:read"));
    }

    private MockHttpServletResponse admin(String code, String step, Object body) throws Exception {
        return call(customer, "POST", "/admin/orders/" + code + "/" + step, body, "order:process", "stock:write");
    }

    private MockHttpServletResponse webhook(byte[] body, String signature) throws Exception {
        return mvc.perform(request(HttpMethod.POST, "/api/v1/webhooks/shipping/fake").content(body)
                .contentType(MediaType.APPLICATION_JSON).header(FakeCarrier.SIGNATURE, signature)).andReturn()
                .getResponse();
    }

    private MockHttpServletResponse call(long user, String method, String path, Object body, String... permissions)
            throws Exception {
        var authorities = List.of(permissions).stream().map(SimpleGrantedAuthority::new).toList();
        var call = request(HttpMethod.valueOf(method), "/api/v1" + path)
                .with(jwt().jwt(token -> token.subject(String.valueOf(user))).authorities(List.copyOf(authorities)));
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(call).andReturn().getResponse();
    }

    private long user() {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                UUID.randomUUID() + "@example.com");
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        var text = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(text).isEqualTo(200);
        return text;
    }
}
