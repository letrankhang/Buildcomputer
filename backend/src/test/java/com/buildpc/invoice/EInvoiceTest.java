package com.buildpc.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import com.buildpc.IntegrationTest;
import com.buildpc.builder.PartFixture;
import com.buildpc.invoice.client.FakeInvoiceProvider;
import com.buildpc.invoice.client.InvoiceData;
import com.buildpc.invoice.client.InvoiceProvider;
import com.buildpc.invoice.client.InvoiceRejectedException;
import com.buildpc.invoice.client.IssuedInvoice;
import com.buildpc.invoice.service.EInvoiceService;
import com.buildpc.order.service.OrderCompleted;
import com.buildpc.order.service.RefundApproved;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class EInvoiceTest {

    static class ScriptedProvider implements InvoiceProvider {

        final Map<UUID, IssuedInvoice> made = new HashMap<>();
        final List<InvoiceData> received = new ArrayList<>();
        boolean answerLost;
        String rejection;

        @Override
        public synchronized Optional<IssuedInvoice> find(UUID key) {
            return Optional.ofNullable(made.get(key));
        }

        @Override
        public synchronized IssuedInvoice issue(InvoiceData invoice) {
            if (rejection != null) {
                throw new InvoiceRejectedException(rejection);
            }
            received.add(invoice);
            var issued = new IssuedInvoice("HD-" + invoice.key(), Instant.parse("2030-01-01T00:00:00Z"));
            made.put(invoice.key(), issued);
            if (answerLost) {
                throw new IllegalStateException("Connection reset");
            }
            return issued;
        }

        @Override
        public byte[] pdf(String number) {
            return number.getBytes(StandardCharsets.UTF_8);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ProviderConfig {
        @Bean
        ScriptedProvider scriptedProvider() {
            return new ScriptedProvider();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired TransactionTemplate transactions;
    @Autowired EInvoiceService invoices;
    @Autowired ScriptedProvider provider;

    private PartFixture parts;
    private long customer;
    private String code;
    private long invoice;

    @BeforeEach
    void setUp() throws Exception {
        provider.made.clear();
        provider.received.clear();
        provider.answerLost = false;
        provider.rejection = null;
        jdbc.update("delete from shipping_rate");
        jdbc.update("insert into shipping_rate (province, fee) values ('HA_NOI', 30000)");
        parts = new PartFixture(jdbc);
        customer = user("CUSTOMER");
        code = place();
        transactions.executeWithoutResult(status -> invoices.prepare(
                new OrderCompleted(code, customer, "0912345678", 0, Instant.now(), 1_030_000, List.of())));
        invoice = jdbc.queryForObject("select id from e_invoice where order_code = ?", Long.class, code);
    }

    @AfterEach
    void tearDown() {
        for (var table : List.of("e_invoice", "stock_reservation", "open_sale", "refund", "payment", "order_item",
                "order_status_history", "orders", "idempotency_key", "user_address", "shipping_rate")) {
            jdbc.update("delete from " + table);
        }
        jdbc.update("delete from app_user where id = ?", customer);
        jdbc.update("delete from product_variant where sku like ?", "%" + parts.mark);
        jdbc.update("delete from product where slug like ?", "%" + parts.mark);
        jdbc.update("delete from brand where slug = ?", parts.mark);
        jdbc.update("delete from outbox_event where event_type like 'order.%' or event_type like 'invoice.%'");
    }

    @Test
    void an_answer_that_gets_lost_does_not_make_a_second_invoice() {
        provider.answerLost = true;
        assertThatThrownBy(() -> invoices.issue(invoice)).hasMessage("Connection reset");
        assertThat(state()).isEqualTo("FAILED");
        invoices.issue(invoice);
        invoices.issue(invoice);
        assertThat(provider.received).hasSize(1);
        assertThat(state()).isEqualTo("ISSUED");
        assertThat(events("invoice.issued")).isEqualTo(1);
    }

    @Test
    void workers_that_ask_at_once_make_one_invoice() throws Exception {
        try (var pool = Executors.newFixedThreadPool(6)) {
            Callable<Boolean> issue = () -> {
                try {
                    invoices.issue(invoice);
                    return true;
                } catch (IllegalStateException busy) {
                    return false;
                }
            };
            var answers = pool.invokeAll(Collections.nCopies(6, issue));
            assertThat(answers).anyMatch(answer -> answer.resultNow());
        }
        assertThat(provider.received).hasSize(1);
        assertThat(events("invoice.issued")).isEqualTo(1);
    }

    @Test
    void the_invoice_adds_up_to_what_the_customer_paid() {
        invoices.issue(invoice);
        var sent = provider.received.getFirst();
        assertThat(sent.total()).isEqualTo(1_030_000);
        assertThat(sent.lines().stream().mapToLong(InvoiceData.Line::amount).sum()).isEqualTo(sent.total());
        assertThat(sent.buyer().taxCode()).isEqualTo("0101234567");
    }

    @Test
    void a_rejected_invoice_is_shown_to_staff_and_can_be_sent_again() throws Exception {
        provider.rejection = "Mã số thuế không tồn tại";
        assertThatThrownBy(() -> invoices.issue(invoice)).isInstanceOf(InvoiceRejectedException.class);
        var staff = user("SALES");
        var list = text(call(staff, "GET", "/admin/e-invoices?status=FAILED", "invoice:read"));
        assertThat(JsonPath.<Boolean>read(list, "$.connected")).isTrue();
        assertThat(JsonPath.<String>read(list, "$.page.items[0].error")).isEqualTo("Mã số thuế không tồn tại");
        assertThat(call(staff, "POST", "/admin/e-invoices/" + invoice + "/retry", "invoice:read").getStatus())
                .isEqualTo(403);
        var waiting = events("invoice.requested");
        assertThat(call(staff, "POST", "/admin/e-invoices/" + invoice + "/retry", "invoice:retry").getStatus())
                .isEqualTo(202);
        assertThat(events("invoice.requested")).isEqualTo(waiting + 1);
        provider.rejection = null;
        invoices.issue(invoice);
        assertThat(call(staff, "POST", "/admin/e-invoices/" + invoice + "/retry", "invoice:retry").getStatus())
                .isEqualTo(409);
    }

    @Test
    void customers_see_only_their_own_issued_invoices() throws Exception {
        assertThat(text(call(customer, "GET", "/e-invoices?order=" + code))).isEqualTo("[]");
        assertThat(call(customer, "GET", "/e-invoices/" + invoice + "/file").getStatus()).isEqualTo(404);
        invoices.issue(invoice);
        String number = JsonPath.read(text(call(customer, "GET", "/e-invoices?order=" + code)), "$[0].number");
        assertThat(text(call(customer, "GET", "/e-invoices/" + invoice + "/file"))).isEqualTo(number);
        assertThat(text(call(customer + 1, "GET", "/e-invoices?order=" + code))).isEqualTo("[]");
        assertThat(call(customer + 1, "GET", "/e-invoices/" + invoice + "/file").getStatus()).isEqualTo(404);
    }

    @Test
    void a_refund_makes_one_adjustment_of_the_original() {
        var refund = jdbc.queryForObject("insert into refund (order_id, amount, created_at) "
                + "select id, 200000, now() from orders where code = ? returning id", Long.class, code);
        for (int time = 0; time < 2; time++) {
            transactions.executeWithoutResult(status ->
                    invoices.adjust(new RefundApproved(code, refund, 200_000)));
        }
        var adjustment = jdbc.queryForObject("select id from e_invoice where refund_id = ?", Long.class, refund);
        assertThatThrownBy(() -> invoices.issue(adjustment)).isInstanceOf(InvoiceRejectedException.class);
        invoices.issue(invoice);
        invoices.issue(adjustment);
        var sent = provider.received.getLast();
        assertThat(sent.total()).isEqualTo(-200_000);
        assertThat(sent.adjustedNumber()).isEqualTo("HD-" + provider.received.getFirst().key());
    }

    @Test
    void the_fake_provider_does_not_start_on_a_real_site() {
        var runner = new ApplicationContextRunner().withUserConfiguration(FakeInvoiceProvider.class)
                .withBean(Clock.class, Clock::systemUTC)
                .withPropertyValues("invoices.fake=true", "orders.site-url=https://shop.example");
        runner.run(context -> assertThat(context.getStartupFailure()).rootCause().hasMessageContaining("FIX"));
        runner.withPropertyValues("orders.site-url=http://localhost", "spring.profiles.active=prod")
                .run(context -> assertThat(context).hasFailed());
    }

    private String state() {
        return jdbc.queryForObject("select status from e_invoice where id = ?", String.class, invoice);
    }

    private int events(String type) {
        return jdbc.queryForObject("select count(*) from outbox_event where event_type = ?", Integer.class, type);
    }

    private String place() throws Exception {
        var address = jdbc.queryForObject("insert into user_address (user_id, recipient, phone, province, ward, "
                + "street, is_default) values (?, 'An', '0912345678', 'HA_NOI', 'P', '1 Phố Huế', false) returning id",
                Long.class, customer);
        var placed = mvc.perform(request(HttpMethod.POST, "/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", UUID.randomUUID())
                .with(jwt().jwt(token -> token.subject(String.valueOf(customer))))
                .content(json.writeValueAsString(Map.of("addressId", address, "paymentMethod", "COD", "note", "",
                        "invoice", Map.of("name", "Công ty A", "taxCode", "0101234567", "address", "Hà Nội",
                                "email", "ketoan@example.com"),
                        "lines", List.of(Map.of("variantId", parts.cpu, "quantity", 1)),
                        "expectedTotal", 1_030_000)))).andReturn().getResponse();
        assertThat(placed.getStatus()).as(text(placed)).isEqualTo(201);
        return JsonPath.read(text(placed), "$.code");
    }

    private MockHttpServletResponse call(long user, String method, String path, String... permissions)
            throws Exception {
        var authorities = Arrays.stream(permissions).map(SimpleGrantedAuthority::new).toList();
        return mvc.perform(request(HttpMethod.valueOf(method), "/api/v1" + path).with(jwt()
                .jwt(token -> token.subject(String.valueOf(user))).authorities(List.copyOf(authorities))))
                .andReturn().getResponse();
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
