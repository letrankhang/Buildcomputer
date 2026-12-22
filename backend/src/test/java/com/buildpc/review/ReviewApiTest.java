package com.buildpc.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import com.buildpc.IntegrationTest;
import com.buildpc.builder.PartFixture;
import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.service.OrderCompleted;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@Transactional
class ReviewApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired ApplicationEventPublisher events;

    private PartFixture parts;
    private long buyer;
    private String slug;

    @BeforeEach
    void setUp() {
        parts = new PartFixture(jdbc);
        slug = "cpu-" + parts.mark;
        buyer = user("Trần Văn An");
    }

    @Test
    void only_a_buyer_reviews_and_only_once_for_each_order_line() throws Exception {
        var stranger = user("B");
        assertThat(waiting(buyer, "DH1")).isEmpty();
        events.publishEvent(completed("DH1"));
        int item = waiting(buyer, "DH1").getFirst();
        assertThat(waiting(stranger, "DH1")).isEmpty();
        assertThat(write(stranger, item, 5).getStatus()).isEqualTo(404);
        assertThat(write(buyer, item, 6).getStatus()).isEqualTo(400);
        assertThat(write(buyer, item, 5).getStatus()).isEqualTo(204);
        assertThat(write(buyer, item, 1).getStatus()).isEqualTo(409);
        assertThat(waiting(buyer, "DH1")).isEmpty();
        events.publishEvent(completed("DH2"));
        assertThat(waiting(buyer, "DH2")).hasSize(1);
    }

    @Test
    void the_public_sees_approved_reviews_and_their_average() throws Exception {
        for (var rating : List.of(5, 4, 4, 1)) {
            var code = "DH" + UUID.randomUUID().toString().substring(0, 8);
            events.publishEvent(completed(code));
            assertThat(write(buyer, waiting(buyer, code).getFirst(), rating).getStatus()).isEqualTo(204);
        }
        assertThat(rating()).isEqualTo(Map.of("average", 0.0, "count", 0));
        List<Integer> ids = JsonPath.read(ok(staff("GET", "?size=100", null)),
                "$.items[?(@.productSlug == '" + slug + "')].review.id");
        for (var id : ids) {
            assertThat(staff("PUT", "/" + id + "/status", Map.of("status", "APPROVED")).getStatus()).isEqualTo(204);
        }
        assertThat(rating()).isEqualTo(Map.of("average", 3.5, "count", 4));
        staff("PUT", "/" + ids.getFirst() + "/status", Map.of("status", "HIDDEN"));
        assertThat(rating()).isEqualTo(Map.of("average", 4.3, "count", 3));
        assertThat(staff("POST", "/" + ids.getLast() + "/reply", Map.of("reply", "Cảm ơn bạn")).getStatus())
                .isEqualTo(204);
        var shown = ok(call(null, "GET", "/products/" + slug + "/reviews", null));
        assertThat(JsonPath.<Integer>read(shown, "$.total")).isEqualTo(3);
        assertThat(JsonPath.<String>read(shown, "$.items[2].reply")).isEqualTo("Cảm ơn bạn");
        assertThat(JsonPath.<String>read(shown, "$.items[0].author")).isEqualTo("T. V. An");
        assertThat(shown).doesNotContain("Trần").doesNotContain("@example.com");
    }

    @ParameterizedTest
    @CsvSource({"PUT,/1/status,review:reply", "POST,/1/reply,review:moderate", "GET,'',order:read"})
    void each_task_needs_its_permission(String method, String path, String permission) throws Exception {
        var body = path.endsWith("reply") ? Map.of("reply", "x") : Map.of("status", "HIDDEN");
        assertThat(call(buyer, method, "/admin/reviews" + path, body, permission).getStatus()).isEqualTo(403);
    }

    @Test
    void a_wishlist_keeps_what_its_owner_likes() throws Exception {
        var cpu = product(parts.cpu);
        assertThat(ok(call(buyer, "PUT", "/wishlist/" + cpu, null))).contains(slug);
        assertThat(call(buyer, "PUT", "/wishlist/" + cpu, null).getStatus()).isEqualTo(200);
        assertThat(ok(call(user("B"), "GET", "/wishlist", null))).isEqualTo("[]");
        assertThat(call(buyer, "PUT", "/wishlist/0", null).getStatus()).isEqualTo(404);
        assertThat(call(null, "GET", "/wishlist", null).getStatus()).isEqualTo(401);
        assertThat(ok(call(buyer, "DELETE", "/wishlist/" + cpu, null))).isEqualTo("[]");
    }

    @Test
    void a_comparison_marks_the_rows_that_differ() throws Exception {
        var cpu = product(parts.cpu);
        var other = product(parts.part("cpu", "Other", "{\"socket\": \"AM4\", \"cpu_series\": \"Ryzen 7000\"}", 1));
        var compared = ok(call(null, "GET", "/products/compare?ids=" + other + "&ids=" + cpu, null));
        assertThat(JsonPath.<List<Integer>>read(compared, "$.products[*].id")).containsExactly((int) other, (int) cpu);
        assertThat(JsonPath.<List<List<String>>>read(compared, "$.rows[?(@.label == 'Socket')].values"))
                .containsExactly(List.of("AM4", "AM5"));
        assertThat(JsonPath.<List<Boolean>>read(compared, "$.rows[?(@.label == 'Socket')].differs"))
                .containsExactly(true);
        assertThat(JsonPath.<List<Boolean>>read(compared, "$.rows[?(@.label == 'Thương hiệu')].differs"))
                .containsExactly(false);
        assertThat(call(null, "GET", "/products/compare?ids=" + cpu + "&ids=" + product(parts.board), null).getStatus())
                .isEqualTo(409);
        assertThat(call(null, "GET", "/products/compare?ids=1&ids=2&ids=3&ids=4&ids=5", null).getStatus()).isEqualTo(400);
        assertThat(call(null, "GET", "/products/compare?ids=" + cpu + "&ids=", null).getStatus()).isEqualTo(400);
    }

    @Test
    void laptops_of_different_kinds_can_be_compared() throws Exception {
        assertThat(group("laptop-gaming")).isEqualTo(group("laptop-van-phong"));
        assertThat(group("cpu")).isNotEqualTo(group("ram"));
    }

    private int group(String category) throws Exception {
        var id = product(parts.part(category, "Khác " + category, "{}", 1));
        var found = jdbc.queryForObject("select slug from product where id = ?", String.class, id);
        return JsonPath.read(ok(call(null, "GET", "/products/" + found, null)), "$.compareGroup");
    }

    private OrderCompleted completed(String code) {
        var document = jdbc.queryForObject("insert into stock_document (type, status, warehouse_id, reason, created_by, "
                + "created_at, version) select 'ISSUE', 'DRAFT', id, '', 'a', now(), 0 from warehouse "
                + "order by id limit 1 returning id", Long.class);
        return new OrderCompleted(code, buyer, "0912345678", document, Instant.now(), 1L,
                List.of(new OrderLine(parts.cpu, "CPU", "CPU", 1L, 1, 0L, 0)));
    }

    private Map<String, Object> rating() throws Exception {
        return JsonPath.read(ok(call(null, "GET", "/products/" + slug, null)), "$.rating");
    }

    private List<Integer> waiting(long user, String code) throws Exception {
        return JsonPath.read(ok(call(user, "GET", "/reviews/waiting?order=" + code, null)), "$[*].itemId");
    }

    private MockHttpServletResponse write(long user, int item, int rating) throws Exception {
        return call(user, "POST", "/reviews", Map.of("itemId", item, "rating", rating, "content", "Tốt"));
    }

    private MockHttpServletResponse staff(String method, String path, Object body) throws Exception {
        return call(buyer, method, "/admin/reviews" + path, body, "review:moderate", "review:reply");
    }

    private MockHttpServletResponse call(Long user, String method, String path, Object body, String... permissions)
            throws Exception {
        var call = request(HttpMethod.valueOf(method), "/api/v1" + path);
        if (user != null) {
            var granted = Stream.of(permissions).map(SimpleGrantedAuthority::new).toArray(GrantedAuthority[]::new);
            call.with(jwt().jwt(token -> token.subject(user.toString())).authorities(granted));
        }
        if (body != null) {
            call.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(call).andReturn().getResponse();
    }

    private long product(long variant) {
        return jdbc.queryForObject("select product_id from product_variant where id = ?", Long.class, variant);
    }

    private long user(String name) {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', ?, id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                UUID.randomUUID() + "@example.com", name);
    }

    private static String ok(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(text(response)).isEqualTo(200);
        return text(response);
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
