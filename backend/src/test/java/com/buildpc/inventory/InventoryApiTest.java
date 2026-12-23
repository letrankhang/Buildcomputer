package com.buildpc.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.buildpc.inventory.service.StockService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@Transactional
class InventoryApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired StockService stocks;

    private String mark;
    private long admin;
    private long supplier;
    private long mouse;
    private long gpu;

    @BeforeEach
    void setUp() throws Exception {
        mark = UUID.randomUUID().toString().substring(0, 8);
        admin = jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'ADMIN' returning id", Long.class,
                mark + "@example.com");
        supplier = id(ok("POST", "suppliers", supplier("NCC " + mark)));
        mouse = variant("MOUSE", 0);
        gpu = variant("GPU", 36);
    }

    @ParameterizedTest
    @CsvSource({
        "stock:write supplier:write,   GET,    stocks",
        "stock:write supplier:write,   GET,    stock-movements",
        "stock:write supplier:write,   GET,    stock-documents",
        "stock:write supplier:write,   GET,    stock-documents/1",
        "stock:read stock:approve,     PUT,    stocks/1/threshold",
        "stock:read stock:approve,     POST,   stock-documents",
        "stock:read stock:approve,     PUT,    stock-documents/1",
        "stock:read stock:approve,     POST,   stock-documents/1/cancel",
        "stock:read stock:write,       POST,   stock-documents/1/approve",
        "stock:read stock:approve,     GET,    suppliers",
        "stock:read stock:approve,     POST,   stock-transfers",
        "stock:read stock:approve,     PUT,    stock-transfers/1",
        "stock:write stock:approve,    GET,    warehouses",
        "stock:read stock:write,       POST,   warehouses",
        "stock:read stock:write,       PUT,    warehouses/1",
        "stock:read stock:write,       POST,   suppliers",
        "stock:read stock:write,       PUT,    suppliers/1",
        "stock:read stock:write,       DELETE, suppliers/1",
    })
    void every_action_needs_its_own_permission(String permissions, String method, String path) throws Exception {
        Object body = path.startsWith("suppliers") ? supplier("A") : path.startsWith("warehouses")
                ? Map.of("name", "A", "address", "") : path.startsWith("stock-transfers")
                ? transfer(1, 2, mouse, 1) : path.endsWith("threshold")
                ? Map.of("lowThreshold", 1) : path.endsWith("cancel") || path.endsWith("approve")
                ? Map.of("version", 0) : document("RECEIPT", "", line(mouse, 1));
        assertThat(call(permissions, method, path, body).getStatus()).isEqualTo(403);
    }

    @Test
    void staff_roles_have_the_permissions_of_the_matrix() {
        assertThat(permissions("WAREHOUSE")).containsExactly("stock:read", "stock:write", "supplier:write");
        assertThat(permissions("SALES")).containsExactly("stock:read");
        assertThat(permissions("ADMIN")).contains("stock:approve", "stock:read", "stock:write", "supplier:write");
    }

    @Test
    void stock_changes_only_when_a_document_is_approved_and_equals_its_movements() throws Exception {
        var receipt = ok("POST", "stock-documents", document("RECEIPT", "", line(mouse, 10)));
        assertThat(onHand(mouse)).isZero();
        approve(receipt);
        assertThat(onHand(mouse)).isEqualTo(10);

        approve(ok("POST", "stock-documents", document("ISSUE", "Hàng trưng bày", line(mouse, 3))));
        approve(ok("POST", "stock-documents", document("STOCKTAKE", "Đếm lại", line(mouse, 5))));
        assertThat(onHand(mouse)).isEqualTo(5);

        var history = ok("GET", "stock-movements?variantId=" + mouse, null);
        assertThat(JsonPath.<List<Integer>>read(history, "$.items[*].quantity")).containsExactly(-2, -3, 10);
        assertThat(JsonPath.<List<Integer>>read(history, "$.items[*].before")).containsExactly(7, 10, 0);
        assertThat(JsonPath.<List<Integer>>read(history, "$.items[*].after")).containsExactly(5, 7, 10);
        assertThat(JsonPath.<List<String>>read(history, "$.items[*].createdBy")).containsOnly(mark + "@example.com");
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'STOCK_APPROVED' "
                + "and actor_id = ?", Integer.class, admin)).isEqualTo(3);
        assertThatThrownBy(() -> jdbc.update("delete from stock_movement where variant_id = ?", mouse))
                .hasMessageContaining("append-only");
    }

    @Test
    void closed_and_changed_documents_cannot_be_approved() throws Exception {
        var receipt = ok("POST", "stock-documents", document("RECEIPT", "", line(mouse, 10)));
        var form = document("RECEIPT", "", line(mouse, 99));
        form.put("version", version(receipt));
        var changed = ok("PUT", "stock-documents/" + id(receipt), form);
        assertThat(version(changed)).isGreaterThan(version(receipt));
        assertError(send("POST", "stock-documents/" + id(receipt) + "/approve", Map.of("version", version(receipt))),
                409, "CONCURRENT_UPDATE");
        approve(changed);
        for (var action : List.of("approve", "cancel")) {
            assertError(send("POST", "stock-documents/" + id(receipt) + "/" + action, Map.of("version", 2)), 409,
                    "DOCUMENT_CLOSED");
        }
        assertThat(onHand(mouse)).isEqualTo(99);
    }

    @Test
    void goods_with_a_warranty_leave_only_with_all_serials() throws Exception {
        approve(ok("POST", "stock-documents", document("RECEIPT", "", line(gpu, 5))));
        var missing = ok("POST", "stock-documents", document("ISSUE", "Xuất", line(gpu, 2, "sn-1")));
        assertError(send("POST", "stock-documents/" + id(missing) + "/approve", Map.of("version", 0)), 409,
                "SERIAL_MISSING");
        approve(ok("POST", "stock-documents", document("ISSUE", "Xuất", line(gpu, 2, "sn-1", "sn-2"))));
        assertThat(onHand(gpu)).isEqualTo(3);

        var again = ok("POST", "stock-documents", document("ISSUE", "Xuất", line(gpu, 1, "SN-2")));
        assertError(send("POST", "stock-documents/" + id(again) + "/approve", Map.of("version", 0)), 409,
                "SERIAL_USED");
        assertError(send("POST", "stock-documents", document("ISSUE", "Xuất", line(gpu, 2, "a", "A"))), 400,
                "SERIAL_REPEATED");
        assertError(send("POST", "stock-documents", document("ISSUE", "Xuất", line(gpu, 1, "a", "b"))), 400,
                "SERIAL_TOO_MANY");
    }

    @Test
    void stock_never_falls_below_what_orders_hold() throws Exception {
        approve(ok("POST", "stock-documents", document("RECEIPT", "", line(mouse, 10))));
        stocks.reserve("DH-" + mark, Map.of(mouse, 8));
        for (var document : List.of(document("ISSUE", "Xuất", line(mouse, 3)),
                document("STOCKTAKE", "Thiếu", line(mouse, 7)))) {
            var saved = ok("POST", "stock-documents", document);
            assertError(send("POST", "stock-documents/" + id(saved) + "/approve", Map.of("version", 0)), 409,
                    "STOCK_NOT_ENOUGH");
        }
        stocks.release("DH-" + mark);
        stocks.release("DH-" + mark);
        assertThat(stocks.available(List.of(mouse))).containsEntry(mouse, 10);
    }

    @Test
    void a_count_corrects_only_the_difference_found_when_counting() throws Exception {
        approve(ok("POST", "stock-documents", document("RECEIPT", "", line(mouse, 10))));
        var count = ok("POST", "stock-documents", document("STOCKTAKE", "Mất 1", line(mouse, 9)));
        approve(ok("POST", "stock-documents", document("ISSUE", "Xuất", line(mouse, 4))));
        approve(count);
        assertThat(onHand(mouse)).isEqualTo(5);
    }

    @Test
    void incomplete_documents_are_refused() throws Exception {
        assertError(send("POST", "stock-documents", document("ISSUE", " ", line(mouse, 1))), 400, "REASON_REQUIRED");
        assertError(send("POST", "stock-documents", document("STOCKTAKE", "", line(mouse, 1))), 400,
                "REASON_REQUIRED");
        assertThat(send("POST", "stock-documents", document("STOCKTAKE", "", line(mouse, 0))).getStatus())
                .isEqualTo(201);
        assertError(send("POST", "stock-documents", document("RECEIPT", "", line(mouse, 0))), 400,
                "QUANTITY_REQUIRED");
        assertError(send("POST", "stock-documents", document("RECEIPT", "", line(mouse, 1), line(mouse, 2))), 400,
                "DUPLICATE_LINE");
        assertError(send("POST", "stock-documents", document("RECEIPT", "", line(999_999, 1))), 404, "NOT_FOUND");
        var form = document("RECEIPT", "", line(mouse, 1));
        form.put("supplierId", null);
        assertError(send("POST", "stock-documents", form), 400, "SUPPLIER_REQUIRED");
    }

    @Test
    void low_stock_is_listed_by_its_own_threshold() throws Exception {
        approve(ok("POST", "stock-documents", document("RECEIPT", "", line(mouse, 5), line(gpu, 5))));
        assertThat(lowSkus()).isEmpty();
        assertThat(send("PUT", "stocks/" + mouse + "/threshold", Map.of("lowThreshold", 5)).getStatus())
                .isEqualTo(204);
        assertThat(lowSkus()).containsExactly("MOUSE-" + mark.toUpperCase());
    }

    @Test
    void two_warehouses_cannot_share_a_name() throws Exception {
        ok("POST", "warehouses", Map.of("name", "Kho " + mark, "address", "Quận 7"));
        assertError(send("POST", "warehouses", Map.of("name", "KHO " + mark, "address", "")), 409, "WAREHOUSE_EXISTS");
    }

    @Test
    void goods_move_between_warehouses_with_two_movements() throws Exception {
        approve(ok("POST", "stock-documents", document("RECEIPT", "", line(mouse, 10))));
        var main = jdbc.queryForObject("select min(id) from warehouse", Long.class);
        var second = id(ok("POST", "warehouses", Map.of("name", "Kho " + mark, "address", "Quận 7")));
        var draft = ok("POST", "stock-transfers", transfer(main, second, mouse, 9));
        assertThat(perWarehouse(mouse)).containsExactly(10);
        var form = new HashMap<>(transfer(main, second, mouse, 4));
        form.put("version", version(draft));
        approve(ok("PUT", "stock-transfers/" + id(draft), form));
        assertThat(perWarehouse(mouse)).containsExactly(6, 4);
        assertThat(stocks.available(List.of(mouse))).containsEntry(mouse, 10);
        var history = ok("GET", "stock-movements?variantId=" + mouse, null);
        assertThat(JsonPath.<List<Integer>>read(history, "$.items[*].quantity")).containsExactly(4, -4, 10);
        assertThat(JsonPath.<String>read(history, "$.items[0].warehouse")).isEqualTo("Kho " + mark);

        stocks.reserve("DH-" + mark, Map.of(mouse, 8));
        var held = ok("POST", "stock-transfers", transfer(second, main, mouse, 3));
        assertError(send("POST", "stock-documents/" + id(held) + "/approve", Map.of("version", 0)), 409,
                "STOCK_NOT_ENOUGH");
        assertThat(perWarehouse(mouse)).containsExactly(6, 4);

        var listed = ok("GET", "stocks?warehouseId=" + second + "&q=" + mark, null);
        assertThat(JsonPath.<List<Integer>>read(listed, "$.items[0].warehouses[*].available")).containsExactly(0, 2);
        assertThat(JsonPath.<Integer>read(listed, "$.items[0].onHand")).isEqualTo(10);
        assertThat(JsonPath.<Integer>read(ok("GET", "stocks?warehouseId=" + second, null), "$.total")).isEqualTo(1);
    }

    @Test
    void a_count_and_a_receipt_belong_to_the_chosen_warehouse() throws Exception {
        var second = id(ok("POST", "warehouses", Map.of("name", "Kho " + mark, "address", "")));
        var receipt = document("RECEIPT", "", line(mouse, 5));
        receipt.put("warehouseId", second);
        approve(ok("POST", "stock-documents", receipt));
        var count = document("STOCKTAKE", "Mất 1", line(mouse, 4));
        count.put("warehouseId", second);
        var saved = ok("POST", "stock-documents", count);
        assertThat(JsonPath.<Integer>read(saved, "$.lines[0].expected")).isEqualTo(5);
        approve(saved);
        assertThat(perWarehouse(mouse)).containsExactly(4);
    }

    @Test
    void impossible_transfers_are_refused() throws Exception {
        var main = jdbc.queryForObject("select min(id) from warehouse", Long.class);
        assertError(send("POST", "stock-transfers", transfer(main, main, mouse, 1)), 400, "SAME_WAREHOUSE");
        assertError(send("POST", "stock-transfers", transfer(main, 999_999, mouse, 1)), 404, "NOT_FOUND");
        assertThat(send("POST", "stock-transfers", transfer(main, 999_999, mouse, 0)).getStatus()).isEqualTo(400);
        assertError(send("POST", "stock-documents", document("TRANSFER", "", line(mouse, 1))), 400, "DOCUMENT_TYPE");
    }

    @Test
    void used_suppliers_and_variants_cannot_be_deleted() throws Exception {
        ok("POST", "stock-documents", document("RECEIPT", "", line(mouse, 5)));
        assertError(send("DELETE", "suppliers/" + supplier, null), 409, "SUPPLIER_IN_USE");
    }

    @Test
    void a_variant_in_a_document_cannot_be_deleted() throws Exception {
        ok("POST", "stock-documents", document("RECEIPT", "", line(mouse, 5)));
        assertError(call("product:write", "DELETE", "variants/" + mouse, null), 409, "VARIANT_IN_USE");
    }

    private long variant(String code, int warrantyMonths) {
        var key = code + "-" + mark.toUpperCase();
        return jdbc.queryForObject("""
                with b as (insert into brand (name, slug, active) values ('B', ?, true) returning id),
                     p as (insert into product (category_id, brand_id, name, slug, description, warranty_months,
                                                warranty_policy, active, created_at, version)
                           select (select id from category where slug = 'phu-kien'), b.id, ?, ?, '', ?, '', false,
                                  now(), 0 from b returning id)
                insert into product_variant (product_id, sku, name, specs, list_price, position, active, coming_soon, search_text, version)
                select p.id, ?, '', '{}', 1000, 1, true, false, '', 0 from p returning id
                """, Long.class, key, key, key, warrantyMonths, key);
    }

    @SafeVarargs
    private final Map<String, Object> document(String type, String reason, Map<String, Object>... lines) {
        var form = new HashMap<String, Object>(Map.of("type", type, "reason", reason, "lines", List.of(lines)));
        if (type.equals("RECEIPT")) {
            form.put("supplierId", supplier);
            List.of(lines).forEach(line -> line.put("unitCost", 500));
        }
        return form;
    }

    private static Map<String, Object> line(long variantId, int quantity, String... serials) {
        return new HashMap<>(Map.of("variantId", variantId, "quantity", quantity, "serials", List.of(serials)));
    }

    private static Map<String, Object> transfer(long from, long to, long variantId, int quantity) {
        return Map.of("fromWarehouseId", from, "toWarehouseId", to, "reason", "",
                "lines", List.of(Map.of("variantId", variantId, "quantity", quantity)));
    }

    private List<Integer> perWarehouse(long variantId) {
        var amounts = jdbc.queryForList("select on_hand from stock where variant_id = ? order by warehouse_id",
                Integer.class, variantId);
        assertThat(jdbc.queryForList("select sum(quantity)::int from stock_movement where variant_id = ? "
                + "group by warehouse_id order by warehouse_id", Integer.class, variantId)).isEqualTo(amounts);
        return amounts;
    }

    private static Map<String, Object> supplier(String name) {
        return Map.of("name", name, "phone", "", "email", "", "address", "", "note", "", "active", true);
    }

    private void approve(String document) throws Exception {
        ok("POST", "stock-documents/" + id(document) + "/approve", Map.of("version", version(document)));
    }

    private int onHand(long variantId) {
        var sum = jdbc.queryForObject("select coalesce(sum(quantity), 0) from stock_movement where variant_id = ?",
                Integer.class, variantId);
        assertThat(jdbc.queryForList("select on_hand from stock where variant_id = ?", Integer.class, variantId))
                .allMatch(sum::equals);
        return sum;
    }

    private List<String> lowSkus() throws Exception {
        return JsonPath.read(ok("GET", "stocks?low=true&q=" + mark, null), "$.items[*].sku");
    }

    private List<String> permissions(String role) {
        return jdbc.queryForList("select p.code from permission p join role_permission rp on rp.permission_id = p.id "
                + "join role r on r.id = rp.role_id where r.code = ? and p.code ~ '^(stock|supplier):' "
                + "order by p.code", String.class, role);
    }

    private static long id(String body) {
        return JsonPath.<Integer>read(body, "$.id");
    }

    private static int version(String body) {
        return JsonPath.read(body, "$.version");
    }

    private String ok(String method, String path, Object body) throws Exception {
        var response = send(method, path, body);
        assertThat(response.getStatus()).as(text(response)).isBetween(200, 201);
        return text(response);
    }

    private MockHttpServletResponse send(String method, String path, Object body) throws Exception {
        return call("stock:read stock:write stock:approve supplier:write", method, path, body);
    }

    private MockHttpServletResponse call(String permissions, String method, String path, Object body)
            throws Exception {
        var request = request(HttpMethod.valueOf(method), "/api/v1/admin/" + path)
                .with(jwt().jwt(token -> token.subject(String.valueOf(admin)))
                        .authorities(AuthorityUtils.createAuthorityList(permissions.split(" "))));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request).andReturn().getResponse();
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    private static void assertError(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).as(text(response)).isEqualTo(status);
        assertThat(JsonPath.<String>read(text(response), "$.code")).isEqualTo(code);
    }
}
