package com.buildpc.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import com.buildpc.IntegrationTest;
import com.buildpc.MutableClock;
import com.buildpc.builder.PartFixture;
import com.buildpc.order.service.OnlinePayments;
import com.buildpc.order.service.OrderService;
import com.buildpc.payment.client.FakeGateway;
import com.buildpc.payment.client.GatewayResult;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@TestPropertySource(properties = "payments.fake=true")
class OnlinePaymentTest {

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock();
        }
    }

    private static final int TOTAL = 1_030_000;

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired FakeGateway gateway;
    @Autowired OnlinePayments payments;
    @Autowired OrderService orders;
    @Autowired MutableClock clock;

    private PartFixture parts;
    private long customer;
    private String code;

    @BeforeEach
    void setUp() throws Exception {
        clock.reset();
        jdbc.update("delete from shipping_rate");
        jdbc.update("insert into shipping_rate (province, fee) values ('HA_NOI', 30000)");
        parts = new PartFixture(jdbc);
        customer = user();
        code = place();
    }

    @AfterEach
    void tearDown() {
        clock.reset();
        for (var table : List.of("payment_event", "payment_session", "stock_reservation", "open_sale", "refund", "payment",
                "order_item", "order_status_history", "orders", "idempotency_key", "user_address", "shipping_rate")) {
            jdbc.update("delete from " + table);
        }
        jdbc.update("delete from app_user where id = ?", customer);
        jdbc.update("delete from product_variant where sku like ?", "%" + parts.mark);
        jdbc.update("delete from product where slug like ?", "%" + parts.mark);
        jdbc.update("delete from brand where slug = ?", parts.mark);
        jdbc.update("delete from outbox_event where event_type like 'order.%'");
    }

    @Test
    void a_result_that_arrives_many_times_at_once_counts_once() throws Exception {
        var body = gateway.finish(attempt(), true);
        try (var pool = Executors.newFixedThreadPool(8)) {
            Callable<Integer> send = () -> webhook(body, gateway.sign(body)).getStatus();
            for (var answer : pool.invokeAll(Collections.nCopies(8, send))) {
                assertThat(answer.get()).isEqualTo(204);
            }
        }
        assertThat(status()).isEqualTo("PAID");
        assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isEqualTo(1);
        assertThat(outcomes()).containsExactly("ACCEPTED");
    }

    @Test
    void a_wrong_signature_or_amount_changes_nothing() throws Exception {
        var reference = attempt();
        var body = gateway.finish(reference, true);
        var refused = webhook(body, gateway.sign("other".getBytes(StandardCharsets.UTF_8)));
        assertThat(refused.getStatus()).isEqualTo(400);
        assertThat(outcomes()).isEmpty();
        var less = json.writeValueAsBytes(new GatewayResult("T-1", reference, TOTAL - 1, true));
        assertThat(webhook(less, gateway.sign(less)).getStatus()).isEqualTo(204);
        assertThat(outcomes()).containsExactly("WRONG_AMOUNT");
        assertThat(status()).isEqualTo("UNPAID");
    }

    @Test
    void money_after_the_order_expired_becomes_a_refund() throws Exception {
        var reference = attempt();
        clock.advance(Duration.ofMinutes(16));
        assertThat(orders.cancelExpired(10)).isEqualTo(1);
        var body = gateway.finish(reference, true);
        webhook(body, gateway.sign(body));
        assertThat(jdbc.queryForObject("select amount from refund", Integer.class)).isEqualTo(TOTAL);
        assertThat(open(customer).getStatus()).isEqualTo(409);
    }

    @Test
    void a_lost_result_is_asked_for_after_five_minutes() throws Exception {
        gateway.finish(attempt(), true);
        payments.askForMissedResults();
        assertThat(status()).isEqualTo("UNPAID");
        clock.advance(Duration.ofMinutes(6));
        payments.askForMissedResults();
        assertThat(status()).isEqualTo("PAID");
    }

    @Test
    void a_second_payment_of_the_same_order_is_shown_to_the_staff() throws Exception {
        for (var attempt : List.of(attempt(), attempt())) {
            var body = gateway.finish(attempt, true);
            webhook(body, gateway.sign(body));
        }
        var seen = call(customer, "GET", "/admin/orders/" + code, null, "order:read");
        assertThat(JsonPath.<List<String>>read(text(seen), "$.onlinePayments[*].outcome"))
                .containsExactly("ACCEPTED", "EXTRA");
    }

    @Test
    void a_failed_attempt_can_be_repeated_until_it_is_paid() throws Exception {
        var body = gateway.finish(attempt(), false);
        webhook(body, gateway.sign(body));
        assertThat(status()).isEqualTo("UNPAID");
        assertThat(open(customer).getStatus()).isEqualTo(200);
        assertThat(outcomes()).containsExactly("FAILED");
    }

    @Test
    void only_the_owner_pays_and_nobody_confirms_an_online_payment_by_hand() throws Exception {
        var other = user();
        assertThat(open(other).getStatus()).isEqualTo(404);
        jdbc.update("delete from app_user where id = ?", other);
        assertThat(call(customer, "POST", "/admin/orders/" + code + "/payment", Map.of("note", ""),
                "payment:confirm").getStatus()).isEqualTo(409);
        assertThat(call(customer, "POST", "/payments/" + code + "/session", Map.of("provider", "none")).getStatus())
                .isEqualTo(404);
    }

    @Test
    void the_fake_gateway_does_not_start_on_a_real_site() {
        var runner = new ApplicationContextRunner().withUserConfiguration(FakeGateway.class)
                .withBean(JsonMapper.class, JsonMapper::new)
                .withPropertyValues("payments.fake=true", "orders.site-url=https://shop.example");
        runner.run(context -> assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("FIX"));
        runner.withPropertyValues("orders.site-url=http://localhost", "spring.profiles.active=prod")
                .run(context -> assertThat(context).hasFailed());
        runner.withPropertyValues("payments.fake=false")
                .run(context -> assertThatThrownBy(() -> context.getBean(FakeGateway.class)).isNotNull());
    }

    private long attempt() throws Exception {
        String url = JsonPath.read(text(open(customer)), "$.url");
        return Long.parseLong(url.substring(url.lastIndexOf('/') + 1));
    }

    private MockHttpServletResponse open(long user) throws Exception {
        return call(user, "POST", "/payments/" + code + "/session", Map.of("provider", "fake"));
    }

    private MockHttpServletResponse webhook(byte[] body, String signature) throws Exception {
        return mvc.perform(request(HttpMethod.POST, "/api/v1/webhooks/payments/fake").content(body)
                .contentType(MediaType.APPLICATION_JSON).header(FakeGateway.SIGNATURE, signature)).andReturn()
                .getResponse();
    }

    private String place() throws Exception {
        var address = jdbc.queryForObject("insert into user_address (user_id, recipient, phone, province, ward, "
                + "street, is_default) values (?, 'An', '0912345678', 'HA_NOI', 'P', '1 Phố Huế', false) returning id",
                Long.class, customer);
        var placed = mvc.perform(request(HttpMethod.POST, "/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", UUID.randomUUID())
                .with(jwt().jwt(token -> token.subject(String.valueOf(customer))))
                .content(json.writeValueAsString(Map.of("addressId", address, "paymentMethod", "ONLINE", "note", "",
                        "lines", List.of(Map.of("variantId", parts.cpu, "quantity", 1)), "expectedTotal", TOTAL))))
                .andReturn().getResponse();
        assertThat(placed.getStatus()).as(text(placed)).isEqualTo(201);
        assertThat(JsonPath.<String>read(text(placed), "$.payBefore")).isEqualTo("2030-01-01T00:15:00Z");
        return JsonPath.read(text(placed), "$.code");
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

    private String status() {
        return jdbc.queryForObject("select payment_status from orders where code = ?", String.class, code);
    }

    private List<String> outcomes() {
        return jdbc.queryForList("select outcome from payment_event order by id", String.class);
    }

    private long user() {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                UUID.randomUUID() + "@example.com");
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
