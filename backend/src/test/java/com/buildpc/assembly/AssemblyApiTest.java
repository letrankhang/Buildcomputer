package com.buildpc.assembly;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.buildpc.builder.PartFixture;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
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
class AssemblyApiTest {

    private static final int FEE = 500_000;
    private static final int TOTAL = 8_000_000 + 30_000 + FEE;
    private static final Map<String, Object> RESULT = Map.of("result", "Chạy 2 giờ, nhiệt độ ổn định");
    private static final Map<String, Object> REASON = Map.of("reason", "Khách đổi ý");

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired EntityManager entities;

    private PartFixture parts;
    private List<String> build;
    private long customer;
    private long staff;

    @BeforeEach
    void setUp() {
        jdbc.update("update store_setting set assembly_fee = ?, bank_name = 'VCB', bank_account = '1', "
                + "bank_owner = 'A'", FEE);
        jdbc.update("delete from shipping_rate");
        jdbc.update("insert into shipping_rate (province, fee) values ('HA_NOI', 30000)");
        parts = new PartFixture(jdbc);
        build = parts.completeBuild();
        customer = user("CUSTOMER");
        staff = user("ADMIN");
    }

    @Test
    void the_fee_is_added_once_for_each_computer_and_removing_a_part_removes_the_service() throws Exception {
        var cart = buy(true);
        assertThat(JsonPath.<List<Integer>>read(cart, "$.assemblies[*].id")).hasSize(1);
        assertThat(JsonPath.<Integer>read(preview(assemblies(cart)), "$.assemblyFee")).isEqualTo(FEE);
        assertThat(JsonPath.<Integer>read(preview(List.of()), "$.assemblyFee")).isZero();
        var two = buy(true);
        assertThat(JsonPath.<Integer>read(preview(assemblies(two)), "$.assemblyFee")).isEqualTo(2 * FEE);
        var one = ok(mine("PUT", "/cart/items/" + parts.cpu, Map.of("quantity", 1)));
        assertThat(assemblies(one)).hasSize(1);
        var none = ok(mine("DELETE", "/cart/items/" + parts.cpu, null));
        assertThat(assemblies(none)).isEmpty();
    }

    @Test
    void the_service_is_only_sold_while_it_has_a_price_and_to_the_owner_of_the_cart() throws Exception {
        var ids = assemblies(buy(true));
        var other = user("CUSTOMER");
        assertError(call(other, "POST", "/orders/preview", previewBody(ids)), 409, "ASSEMBLY_CHANGED");
        jdbc.update("update store_setting set assembly_fee = null");
        entities.clear();
        assertError(mine("POST", "/orders/preview", previewBody(ids)), 409, "ASSEMBLY_CLOSED");
        assertError(add(save(), true), 409, "ASSEMBLY_CLOSED");
    }

    @Test
    void parts_leave_the_warehouse_when_handed_over_and_a_failed_part_changes_the_serial() throws Exception {
        jdbc.update("update product set warranty_months = 36 where id = (select product_id from product_variant "
                + "where id = ?)", parts.cpu);
        var code = order("COD", TOTAL);
        ok(act(code, "confirm", null));
        assertError(act(code, "ship", ship()), 409, "ASSEMBLY_NOT_PASSED");
        assertError(ticket(code, "issue", Map.of("serials", Map.of())), 409, "SERIAL_MISSING");
    }

    @Test
    void a_tested_computer_is_shipped_with_the_serials_it_was_built_with() throws Exception {
        jdbc.update("update product set warranty_months = 36 where id = (select product_id from product_variant "
                + "where id = ?)", parts.cpu);
        var code = order("COD", TOTAL);
        ok(act(code, "confirm", null));
        ok(ticket(code, "issue", Map.of("serials", Map.of(parts.cpu, List.of("BAD1")))));
        assertThat(stock(parts.cpu)).containsExactly(4, 0);
        assertThat(stock(ram())).containsExactly(3, 0);
        ok(ticket(code, "accept", null));
        ok(ticket(code, "test", null));
        ok(ticket(code, "fail", Map.of("result", "CPU quá nóng")));
        var replaced = ok(ticket(code, "replace", Map.of("variantId", parts.cpu, "faultySerial", "bad1",
                "newSerial", "good1", "reason", "Quá nóng")));
        assertThat(JsonPath.<List<String>>read(replaced, "$.goods[*].serials[*]")).containsExactly("GOOD1");
        assertThat(stock(parts.cpu)).containsExactly(3, 0);
        assertThat(jdbc.queryForObject("select sum(quantity) from stock_movement where variant_id = ?", Integer.class,
                parts.cpu)).isEqualTo(-2);
        ok(ticket(code, "test", null));
        ok(ticket(code, "pass", RESULT));
        var shipped = ok(act(code, "ship", ship()));
        assertThat(JsonPath.<List<String>>read(shipped, "$.goods[*].serials[*]")).containsExactly("GOOD1");
        assertThat(JsonPath.<String>read(shipped, "$.order.assembly")).isEqualTo("PASSED");
        ok(act(code, "delivery-failed", REASON));
        ok(act(code, "take-back", null));
        assertThat(stock(parts.cpu)).containsExactly(4, 0);
        assertThat(jdbc.queryForList("select serial from serial_item where variant_id = ?", String.class, parts.cpu))
                .containsExactly("BAD1");
    }

    @Test
    void a_serial_of_another_order_cannot_be_replaced() throws Exception {
        var code = started();
        assertError(ticket(code, "replace", Map.of("variantId", parts.cpu, "faultySerial", "X1", "newSerial", "X2",
                "reason", "Hỏng")), 400, "SERIAL_UNKNOWN");
    }

    @ParameterizedTest
    @CsvSource({"false,8530000,0", "true,8030000,0"})
    void the_fee_is_kept_once_the_work_has_begun(boolean begun, int refund, int reserved) throws Exception {
        var code = order("BANK_TRANSFER", TOTAL);
        ok(act(code, "payment", Map.of("note", "")));
        ok(act(code, "confirm", null));
        if (begun) {
            ok(ticket(code, "issue", Map.of("serials", Map.of())));
            assertThat(stock(parts.cpu)).containsExactly(4, 0);
        }
        var cancelled = ok(act(code, "cancel", REASON));
        assertThat(JsonPath.<Integer>read(cancelled, "$.refunds[0].amount")).isEqualTo(refund);
        assertThat(stock(parts.cpu)).containsExactly(5, reserved);
        assertError(ticket(code, "accept", null), 409, "TICKET_STATUS");
    }

    @Test
    void work_stops_while_the_customer_asks_to_cancel() throws Exception {
        var code = started();
        ok(mine("POST", "/orders/" + code + "/cancel", REASON));
        assertError(ticket(code, "accept", null), 409, "CANCEL_REQUESTED");
        ok(act(code, "decline-cancel", null));
        ok(ticket(code, "accept", null));
    }

    @Test
    void only_the_technician_who_took_the_ticket_updates_it() throws Exception {
        var code = started();
        assertError(ticket(code, "test", null), 409, "TICKET_NOT_YOURS");
    }

    @Test
    void a_test_result_needs_a_test() throws Exception {
        var code = started();
        ok(ticket(code, "accept", null));
        assertError(ticket(code, "pass", RESULT), 409, "TICKET_STATUS");
    }

    @Test
    void each_step_needs_its_permission() throws Exception {
        var code = started();
        var path = "/admin/assembly-tickets/" + code;
        assertThat(call(staff, "POST", path + "/accept", null, "stock:write").getStatus()).isEqualTo(403);
        assertThat(call(staff, "POST", path + "/issue", Map.of("serials", Map.of()), "assembly:process").getStatus())
                .isEqualTo(403);
        assertThat(mine("GET", path, null).getStatus()).isEqualTo(403);
        var list = ok(call(staff, "GET", "/admin/assembly-tickets?status=ASSEMBLING", null, "assembly:process"));
        assertThat(JsonPath.<List<String>>read(list, "$.items[*].orderCode")).contains(code);
        assertThat(jdbc.queryForList("select p.code from role r join role_permission rp on rp.role_id = r.id "
                + "join permission p on p.id = rp.permission_id where r.code = 'TECHNICIAN'", String.class))
                .containsExactlyInAnyOrder("assembly:process", "order:read", "stock:read", "warranty:read",
                        "warranty:process");
    }

    @Test
    void a_computer_made_of_parts_sells_what_its_parts_allow_and_holds_each_of_them() throws Exception {
        var computer = parts.part("pc", "PC", "{}", 0);
        var template = JsonPath.<Integer>read(text(manage("POST", "/admin/build-templates", Map.of("name", "Mẫu",
                "purpose", "GAMING", "items", json.readTree(PartFixture.json(build))))), "$.id");
        assertThat(manage("POST", "/admin/build-templates/" + template + "/bundle", Map.of("sku", "PC-" + parts.mark))
                .getStatus()).isEqualTo(204);
        var bundles = ok(manage("GET", "/admin/bundles", null));
        assertThat(JsonPath.<List<Integer>>read(bundles, "$[?(@.variantId == " + computer + ")].available"))
                .containsExactly(2);
        ok(mine("POST", "/cart/items", Map.of("variantId", computer, "quantity", 2)));
        assertError(mine("POST", "/cart/items", Map.of("variantId", computer, "quantity", 1)), 409,
                "STOCK_NOT_ENOUGH");

        var code = place("COD", List.of(Map.of("variantId", computer, "quantity", 2)), List.of(), 2_030_000);
        assertThat(stock(parts.cpu)).containsExactly(5, 2);
        assertThat(stock(ram())).containsExactly(5, 4);
        assertError(manage("DELETE", "/admin/bundles/" + computer, null), 409, "BUNDLE_IN_USE");
        ok(act(code, "confirm", null));
        var ticket = ok(call(staff, "GET", "/admin/assembly-tickets/" + code, null, "order:read"));
        assertThat(JsonPath.<Integer>read(ticket, "$.machines[0].quantity")).isEqualTo(2);
        assertThat(JsonPath.<List<String>>read(ticket, "$.machines[0].parts[*].sku")).hasSize(7);
        ok(act(code, "cancel", REASON));
        assertThat(stock(ram())).containsExactly(5, 0);
        assertThat(manage("DELETE", "/admin/bundles/" + computer, null).getStatus()).isEqualTo(204);
    }

    @Test
    void a_part_or_a_computer_with_its_own_stock_cannot_become_a_bundle() throws Exception {
        parts.part("pc", "PC", "{}", 1);
        var template = JsonPath.<Integer>read(text(manage("POST", "/admin/build-templates", Map.of("name", "Mẫu",
                "purpose", "GAMING", "items", json.readTree(PartFixture.json(build))))), "$.id");
        var path = "/admin/build-templates/" + template + "/bundle";
        assertError(manage("POST", path, Map.of("sku", "PC-" + parts.mark)), 409, "BUNDLE_HAS_STOCK");
        assertError(manage("POST", path, Map.of("sku", "CPU-" + parts.mark)), 409, "NOT_A_COMPUTER");
        assertError(manage("POST", path, Map.of("sku", "NONE-" + parts.mark)), 409, "SKU_UNKNOWN");
    }

    private String started() throws Exception {
        var code = order("COD", TOTAL);
        ok(act(code, "confirm", null));
        ok(ticket(code, "issue", Map.of("serials", Map.of())));
        return code;
    }

    private String order(String method, int total) throws Exception {
        return place(method, lines(), assemblies(buy(true)), total);
    }

    private String place(String method, List<Map<String, Object>> lines, List<Integer> assemblies, int total)
            throws Exception {
        var address = jdbc.queryForObject("insert into user_address (user_id, recipient, phone, province, ward, "
                + "street, is_default) values (?, 'An', '0912345678', 'HA_NOI', 'P', '1 Phố Huế', false) returning id",
                Long.class, customer);
        var call = request(HttpMethod.POST, "/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", UUID.randomUUID())
                .with(jwt().jwt(token -> token.subject(String.valueOf(customer))))
                .content(json.writeValueAsString(Map.of("addressId", address, "paymentMethod", method, "note", "",
                        "lines", lines, "assemblyIds", assemblies, "expectedTotal", total)));
        return JsonPath.read(text(mvc.perform(call).andReturn().getResponse()), "$.code");
    }

    private String buy(boolean assemble) throws Exception {
        return ok(add(save(), assemble));
    }

    private int save() throws Exception {
        return JsonPath.read(text(mine("POST", "/builds", Map.of("name", "Máy", "items",
                json.readTree(PartFixture.json(build))))), "$.id");
    }

    private MockHttpServletResponse add(int id, boolean assemble) throws Exception {
        return mine("POST", "/builds/" + id + "/add-to-cart", Map.of("acceptWarnings", true, "assemble", assemble));
    }

    private String preview(List<Integer> ids) throws Exception {
        return ok(mine("POST", "/orders/preview", previewBody(ids)));
    }

    private Map<String, Object> previewBody(List<Integer> ids) {
        var lines = ids.size() < 2 ? lines() : lines().stream().map(line -> Map.of("variantId", line.get("variantId"),
                "quantity", (Object) ((Integer) line.get("quantity") * 2))).toList();
        return Map.of("province", "HA_NOI", "lines", lines, "assemblyIds", ids);
    }

    private List<Map<String, Object>> lines() {
        return build.stream().map(item -> item.split(":")).map(item -> Map.<String, Object>of("variantId",
                Long.valueOf(item[1]), "quantity", Integer.valueOf(item[2]))).toList();
    }

    private long ram() {
        return Long.parseLong(build.get(2).split(":")[1]);
    }

    private static List<Integer> assemblies(String cart) {
        return JsonPath.read(cart, "$.assemblies[*].id");
    }

    private static Map<String, Object> ship() {
        return Map.of("tracking", Map.of("carrier", "GHN", "trackingCode", "VD-1"), "serials", Map.of());
    }

    private MockHttpServletResponse act(String code, String step, Object body) throws Exception {
        return staffCall("POST", "/admin/orders/" + code + "/" + step, body);
    }

    private MockHttpServletResponse ticket(String code, String step, Object body) throws Exception {
        return staffCall("POST", "/admin/assembly-tickets/" + code + "/" + step, body);
    }

    private MockHttpServletResponse manage(String method, String path, Object body) throws Exception {
        return staffCall(method, path, body);
    }

    private MockHttpServletResponse staffCall(String method, String path, Object body) throws Exception {
        var response = call(staff, method, path, body, "order:process", "stock:write", "payment:confirm",
                "assembly:process", "product:write");
        entities.flush();
        entities.clear();
        return response;
    }

    private MockHttpServletResponse mine(String method, String path, Object body) throws Exception {
        var response = call(customer, method, path, body);
        entities.flush();
        entities.clear();
        return response;
    }

    private MockHttpServletResponse call(long user, String method, String path, Object body, String... permissions)
            throws Exception {
        var call = request(HttpMethod.valueOf(method), "/api/v1" + path).header("Origin", "http://localhost")
                .with(jwt().jwt(token -> token.subject(String.valueOf(user)))
                        .authorities(List.copyOf(Arrays.stream(permissions).map(SimpleGrantedAuthority::new).toList())));
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(call).andReturn().getResponse();
    }

    private List<Integer> stock(long variantId) {
        var row = jdbc.queryForMap("select on_hand, reserved from stock where variant_id = ?", variantId);
        return List.of((Integer) row.get("on_hand"), (Integer) row.get("reserved"));
    }

    private long user(String role) {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = ? returning id", Long.class,
                UUID.randomUUID() + "@example.com", role);
    }

    private static String ok(MockHttpServletResponse response) throws Exception {
        var body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(body).isEqualTo(200);
        return body;
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        var body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(body).isEqualTo(201);
        return body;
    }

    private static void assertError(MockHttpServletResponse response, int status, String code) throws Exception {
        var body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(body).isEqualTo(status);
        assertThat(JsonPath.<String>read(body, "$.code")).isEqualTo(code);
    }
}
