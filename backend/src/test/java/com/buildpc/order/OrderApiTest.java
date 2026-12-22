package com.buildpc.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import com.buildpc.IntegrationTest;
import com.buildpc.common.mail.Mailer;
import com.buildpc.common.outbox.OutboxHandler;
import com.buildpc.common.outbox.OutboxMessage;
import com.buildpc.order.service.OrderService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@TestPropertySource(properties = "orders.site-url=https://shop.example")
class OrderApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired OrderService orders;
    @Autowired List<OutboxHandler> handlers;
    @MockitoBean Mailer mailer;

    private final String mark = UUID.randomUUID().toString();
    private final List<Long> users = new ArrayList<>();
    private long customer;
    private long address;
    private long mouse;
    private long cable;

    @BeforeEach
    void setUp() {
        jdbc.update("update store_setting set bank_name = 'VCB', bank_account = '0123456789', bank_owner = 'CUA HANG'");
        jdbc.update("delete from shipping_rate");
        jdbc.update("insert into shipping_rate (province, fee) values ('HA_NOI', 30000)");
        customer = user("a");
        address = address(customer, "HA_NOI");
        mouse = variant("mouse", 5, 100_000);
        cable = variant("cable", 3, 20_000);
    }

    @AfterEach
    void tearDown() {
        jdbc.update("update store_setting set bank_name = '', bank_account = '', bank_owner = ''");
        for (var user : users) {
            jdbc.update("delete from stock_reservation where reference in (select code from orders where user_id = ?)",
                    user);
            for (var table : List.of("order_item", "order_status_history")) {
                jdbc.update("delete from " + table + " where order_id in (select id from orders where user_id = ?)",
                        user);
            }
            jdbc.update("delete from orders where user_id = ?", user);
            jdbc.update("delete from idempotency_key where user_id = ?", user);
            jdbc.update("delete from user_address where user_id = ?", user);
            jdbc.update("delete from app_user where id = ?", user);
        }
        jdbc.update("delete from open_sale");
        jdbc.update("delete from product_variant where sku like ?", "%" + mark);
        jdbc.update("delete from product where slug like ?", "%" + mark);
        jdbc.update("delete from brand where slug like ?", "%" + mark);
        jdbc.update("delete from outbox_event where event_type like 'order.%'");
        jdbc.update("delete from shipping_rate");
    }

    @Test
    void an_order_keeps_a_copy_holds_the_goods_and_empties_the_cart() throws Exception {
        jdbc.update("insert into cart (user_id, updated_at) values (?, now())", customer);
        jdbc.update("insert into cart_item select id, ?, 2, now() from cart where user_id = ?", mouse, customer);
        jdbc.update("insert into cart_item select id, ?, 1, now() from cart where user_id = ?", cable, customer);
        var placed = created(place(customer, UUID.randomUUID(), form(230_000, "COD", line(mouse, 2))));
        String code = JsonPath.read(placed, "$.code");
        assertThat(code).matches("DH[2-9A-HJKMNP-Z]{8}");
        assertThat(reserved(mouse)).isEqualTo(2);
        assertThat(jdbc.queryForList("select variant_id from cart_item join cart on cart.id = cart_id "
                + "where user_id = ?", Long.class, customer)).containsExactly(cable);

        jdbc.update("update product set name = 'Tên khác' where slug like ?", "%" + mark);
        jdbc.update("update product_variant set list_price = 1 where id = ?", mouse);
        jdbc.update("delete from user_address where id = ?", address);
        var seen = text(call(customer, "GET", "/" + code, null, null));
        assertThat(JsonPath.<Integer>read(seen, "$.lines[0].unitPrice")).isEqualTo(100_000);
        assertThat(JsonPath.<String>read(seen, "$.lines[0].name")).isEqualTo("Hàng");
        assertThat(JsonPath.<String>read(seen, "$.shipTo.street")).isEqualTo("1 Phố Huế");
        assertThat(JsonPath.<Integer>read(seen, "$.total")).isEqualTo(230_000);
    }

    @Test
    void a_repeated_request_gives_the_same_order_and_a_changed_one_is_refused() throws Exception {
        var key = UUID.randomUUID();
        var form = form(130_000, "COD", line(mouse, 1));
        try (var threads = Executors.newFixedThreadPool(8)) {
            var tasks = Collections.<Callable<String>>nCopies(8,
                    () -> JsonPath.read(created(place(customer, key, form)), "$.code"));
            var codes = new HashSet<String>();
            for (var result : threads.invokeAll(tasks)) {
                codes.add(result.get());
            }
            assertThat(codes).hasSize(1);
        }
        assertThat(reserved(mouse)).isEqualTo(1);
        assertError(place(customer, key, form(230_000, "COD", line(mouse, 2))), 422, "IDEMPOTENCY_KEY_REUSED");
        var other = user("b");
        var otherForm = new HashMap<>(form);
        otherForm.put("addressId", address(other, "HA_NOI"));
        created(place(other, key, otherForm));
        assertThat(reserved(mouse)).isEqualTo(2);
    }

    @Test
    void the_last_item_goes_to_one_of_two_customers() throws Exception {
        jdbc.update("update stock set on_hand = 1 where variant_id = ?", mouse);
        var other = user("b");
        var otherForm = new HashMap<>(form(130_000, "COD", line(mouse, 1)));
        otherForm.put("addressId", address(other, "HA_NOI"));
        try (var threads = Executors.newFixedThreadPool(2)) {
            var results = threads.invokeAll(List.<Callable<Integer>>of(
                    () -> place(customer, UUID.randomUUID(), form(130_000, "COD", line(mouse, 1))).getStatus(),
                    () -> place(other, UUID.randomUUID(), otherForm).getStatus()));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(201, 409);
        }
        assertThat(reserved(mouse)).isEqualTo(1);
    }

    @Test
    void a_refused_order_holds_nothing_and_its_key_can_be_used_again() throws Exception {
        var key = UUID.randomUUID();
        assertError(place(customer, key, form(610_000, "COD", line(mouse, 5), line(cable, 4))), 409,
                "STOCK_NOT_ENOUGH");
        assertError(place(customer, key, form(1, "COD", line(mouse, 1))), 409, "PRICE_CHANGED");
        jdbc.update("update product_variant set active = false where id = ?", cable);
        assertError(place(customer, key, form(50_000, "COD", line(cable, 1))), 409, "NOT_SOLD");
        assertThat(reserved(mouse)).isZero();
        assertThat(reserved(cable)).isZero();
        created(place(customer, key, form(130_000, "COD", line(mouse, 1))));
    }

    @Test
    void only_served_provinces_and_own_addresses_are_accepted() throws Exception {
        var form = new HashMap<>(form(130_000, "COD", line(mouse, 1)));
        form.put("addressId", address(customer, "HUE"));
        assertError(place(customer, UUID.randomUUID(), form), 409, "SHIPPING_UNAVAILABLE");
        form.put("addressId", address(user("b"), "HA_NOI"));
        assertError(place(customer, UUID.randomUUID(), form), 404, "NOT_FOUND");
    }

    @Test
    void customers_do_not_see_orders_of_others() throws Exception {
        String code = JsonPath.read(created(place(customer, UUID.randomUUID(),
                form(130_000, "COD", line(mouse, 1)))), "$.code");
        assertError(call(user("b"), "GET", "/" + code, null, null), 404, "NOT_FOUND");
        assertError(call(null, "GET", "/" + code, null, null), 401, "UNAUTHENTICATED");
    }

    @Test
    void an_unpaid_transfer_expires_and_gives_the_goods_back_once() throws Exception {
        var placed = created(place(customer, UUID.randomUUID(), form(130_000, "BANK_TRANSFER", line(mouse, 1))));
        String code = JsonPath.read(placed, "$.code");
        assertThat(JsonPath.<String>read(placed, "$.transfer.content")).isEqualTo(code);
        created(place(customer, UUID.randomUUID(), form(130_000, "COD", line(mouse, 1))));
        assertThat(orders.cancelExpired(50)).isZero();
        jdbc.update("update orders set expires_at = now() - interval '2 days' where code = ?", code);
        assertThat(orders.cancelExpired(50)).isEqualTo(1);
        assertThat(orders.cancelExpired(50)).isZero();
        assertThat(reserved(mouse)).isEqualTo(1);
        assertThat(JsonPath.<String>read(text(call(customer, "GET", "/" + code, null, null)), "$.status"))
                .isEqualTo("CANCELLED");
        assertThat(jdbc.queryForList("select h.status from order_status_history h join orders o on o.id = h.order_id "
                + "where code = ? order by h.id", String.class, code)).containsExactly("PENDING", "CANCELLED");
    }

    @Test
    void the_mail_has_what_the_customer_needs_to_pay() throws Exception {
        String code = JsonPath.read(created(place(customer, UUID.randomUUID(),
                form(130_000, "BANK_TRANSFER", line(mouse, 1)))), "$.code");
        jdbc.update("update orders set assembly_fee = 20000, total = total + 20000 where code = ?", code);
        var payload = jdbc.queryForObject("select payload::text from outbox_event where event_type = 'order.placed'",
                String.class);
        handlers.stream().filter(handler -> handler.eventType().equals("order.placed")).findFirst().orElseThrow()
                .handle(new OutboxMessage(1, "order.placed", payload));
        var mail = ArgumentCaptor.forClass(String.class);
        Mockito.verify(mailer).send(Mockito.eq("a" + mark + "@example.com"), Mockito.contains(code), mail.capture());
        assertThat(mail.getValue()).contains("Phí lắp ráp: 20.000đ", "Tổng cộng: 150.000đ", "0123456789", "Nội dung: " + code,
                "https://shop.example/don-hang/" + code);
    }

    private long user(String name) {
        var id = jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                name + mark + "@example.com");
        users.add(id);
        return id;
    }

    private long address(long user, String province) {
        return jdbc.queryForObject("insert into user_address (user_id, recipient, phone, province, ward, street, "
                + "is_default) values (?, 'A', '0912345678', ?, 'P', '1 Phố Huế', false) returning id", Long.class,
                user, province);
    }

    private long variant(String name, int stock, long price) {
        var key = name + mark;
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

    private int reserved(long variant) {
        return jdbc.queryForObject("select reserved from stock where variant_id = ?", Integer.class, variant);
    }

    private static Map<String, Object> line(long variant, int quantity) {
        return Map.of("variantId", variant, "quantity", quantity);
    }

    @SafeVarargs
    private Map<String, Object> form(long total, String method, Map<String, Object>... lines) {
        return Map.of("addressId", address, "paymentMethod", method, "note", "", "lines", List.of(lines),
                "expectedTotal", total);
    }

    private MockHttpServletResponse place(long user, UUID key, Object form) throws Exception {
        return call(user, "POST", "", key, form);
    }

    private MockHttpServletResponse call(Long user, String method, String path, UUID key, Object body)
            throws Exception {
        var call = request(HttpMethod.valueOf(method), "/api/v1/orders" + path);
        if (user != null) {
            call.with(jwt().jwt(token -> token.subject(user.toString())));
        }
        if (key != null) {
            call.header("Idempotency-Key", key);
        }
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(call).andReturn().getResponse();
    }

    private static String created(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(text(response)).isEqualTo(201);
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
