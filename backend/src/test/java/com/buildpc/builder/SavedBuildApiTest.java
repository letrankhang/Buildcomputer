package com.buildpc.builder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class SavedBuildApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entities;

    private PartFixture parts;
    private long an;
    private long binh;

    @BeforeEach
    void setUp() {
        parts = new PartFixture(jdbc);
        an = customer();
        binh = customer();
    }

    @Test
    void an_unfinished_build_can_be_saved_changed_and_deleted() throws Exception {
        var id = save(an, List.of("CPU:%d:1".formatted(parts.cpu)));
        var changed = text(as(an, HttpMethod.PUT, "/" + id, body("Máy mới", List.of("MAINBOARD:%d:1"
                .formatted(parts.board)))));
        assertThat(JsonPath.<String>read(changed, "$.name")).isEqualTo("Máy mới");
        assertThat(JsonPath.<List<String>>read(changed, "$.check.items[*].slot")).containsExactly("MAINBOARD");
        assertThat(as(an, HttpMethod.DELETE, "/" + id, "").getStatus()).isEqualTo(204);
        assertThat(JsonPath.<Integer>read(text(as(an, HttpMethod.GET, "", "")), "$.total")).isZero();
    }

    @Test
    void builds_of_other_customers_do_not_exist() throws Exception {
        var id = save(an, parts.completeBuild());
        var path = "/" + id;
        assertThat(as(binh, HttpMethod.GET, path, "").getStatus()).isEqualTo(404);
        assertThat(as(binh, HttpMethod.PUT, path, body("X", List.of("CPU:%d:1".formatted(parts.cpu)))).getStatus())
                .isEqualTo(404);
        assertThat(as(binh, HttpMethod.POST, path + "/share", "").getStatus()).isEqualTo(404);
        assertThat(as(binh, HttpMethod.POST, path + "/add-to-cart",
                "{\"acceptWarnings\": true, \"assemble\": false}").getStatus())
                .isEqualTo(404);
        assertThat(as(binh, HttpMethod.DELETE, path, "").getStatus()).isEqualTo(404);
        assertThat(JsonPath.<Integer>read(text(as(binh, HttpMethod.GET, "", "")), "$.total")).isZero();
    }

    @Test
    void a_shared_build_says_nothing_about_its_owner_until_sharing_stops() throws Exception {
        var id = save(an, parts.completeBuild());
        String code = JsonPath.read(text(as(an, HttpMethod.POST, "/" + id + "/share", "")), "$.code");
        assertThat(JsonPath.<String>read(text(as(an, HttpMethod.POST, "/" + id + "/share", "")), "$.code"))
                .isEqualTo(code);
        var shared = text(anonymous("/api/v1/builds/shared/" + code));
        assertThat(JsonPath.<Integer>read(shared, "$.total")).isEqualTo(8_000_000);
        assertThat(shared).doesNotContain("Máy của Nguyễn An", "example.com", "userId", "name\":\"An");
        assertThat(as(an, HttpMethod.DELETE, "/" + id + "/share", "").getStatus()).isEqualTo(204);
        assertThat(anonymous("/api/v1/builds/shared/" + code).getStatus()).isEqualTo(404);
    }

    @Test
    void a_new_price_is_used_and_pointed_out() throws Exception {
        var id = save(an, List.of("CPU:%d:1".formatted(parts.cpu)));
        jdbc.update("update product_variant set list_price = 1200000 where id = ?", parts.cpu);
        entities.clear();
        var saved = text(as(an, HttpMethod.GET, "/" + id, ""));
        assertThat(JsonPath.<Integer>read(saved, "$.check.total")).isEqualTo(1_200_000);
        assertThat(JsonPath.<Integer>read(saved, "$.priceChanges[0].before")).isEqualTo(1_000_000);
        assertThat(JsonPath.<Integer>read(saved, "$.priceChanges[0].now")).isEqualTo(1_200_000);
    }

    @Test
    void the_whole_build_goes_into_the_cart_or_nothing_does() throws Exception {
        var id = save(an, parts.completeBuild());
        jdbc.update("update stock set on_hand = 0 where variant_id = ?", parts.board);
        var refused = as(an, HttpMethod.POST, "/" + id + "/add-to-cart",
                "{\"acceptWarnings\": true, \"assemble\": false}");
        assertThat(refused.getStatus()).isEqualTo(409);
        assertThat(refused.getContentAsString(StandardCharsets.UTF_8)).contains("BoardAM5", "đã hết hàng");
        assertThat(cartLines()).isZero();
        jdbc.update("update stock set on_hand = 1 where variant_id = ?", parts.board);
        assertThat(as(an, HttpMethod.POST, "/" + id + "/add-to-cart",
                "{\"acceptWarnings\": false, \"assemble\": false}").getStatus())
                .isEqualTo(200);
        assertThat(cartLines()).isEqualTo(7);
        assertThat(as(an, HttpMethod.POST, "/" + id + "/add-to-cart",
                "{\"acceptWarnings\": false, \"assemble\": false}")
                .getContentAsString(StandardCharsets.UTF_8)).contains("chỉ còn 1 sản phẩm, giỏ đang có 1");
    }

    @Test
    void warnings_must_be_read_and_missing_parts_stop_the_purchase() throws Exception {
        var items = new ArrayList<>(parts.completeBuild());
        items.removeIf(item -> item.startsWith("PSU"));
        var missing = save(an, items);
        assertThat(as(an, HttpMethod.POST, "/" + missing + "/add-to-cart",
                "{\"acceptWarnings\": true, \"assemble\": false}").getStatus())
                .isEqualTo(409);
        items.add("PSU:%d:1".formatted(parts.part("nguon-may-tinh", "PSU500",
                PartFixture.PSU.replace("550", "500"), 5)));
        var weak = save(an, items);
        assertThat(as(an, HttpMethod.POST, "/" + weak + "/add-to-cart",
                "{\"acceptWarnings\": false, \"assemble\": false}")
                .getContentAsString(StandardCharsets.UTF_8)).contains("BUILD_WARNINGS");
        assertThat(as(an, HttpMethod.POST, "/" + weak + "/add-to-cart",
                "{\"acceptWarnings\": true, \"assemble\": false}").getStatus())
                .isEqualTo(200);
    }

    @Test
    void suggestions_fit_the_purpose_and_the_budget_and_are_in_stock() throws Exception {
        var complete = parts.completeBuild();
        var template = "{\"name\": \"Mẫu %s\", \"purpose\": \"STREAMING\", \"items\": %s}".formatted(parts.mark,
                PartFixture.json(complete));
        var id = JsonPath.<Integer>read(text(staff(HttpMethod.POST, "", template)), "$.id");
        assertThat(suggested("STREAMING", 8_000_000)).contains("Mẫu " + parts.mark);
        assertThat(suggested("STREAMING", 7_999_999)).doesNotContain("Mẫu " + parts.mark);
        assertThat(suggested("GAMING", 8_000_000)).doesNotContain("Mẫu " + parts.mark);
        jdbc.update("update stock set on_hand = 0 where variant_id = ?", parts.cpu);
        assertThat(suggested("STREAMING", 8_000_000)).doesNotContain("Mẫu " + parts.mark);
        jdbc.update("update stock set on_hand = 5 where variant_id = ?", parts.cpu);
        text(staff(HttpMethod.PUT, "/" + id, "{\"name\": \"M\", \"purpose\": \"STREAMING\", \"active\": false}"));
        assertThat(suggested("STREAMING", 8_000_000)).doesNotContain("M");
        assertThat(staff(HttpMethod.DELETE, "/" + id, "").getStatus()).isEqualTo(204);
        assertThat(staff(HttpMethod.DELETE, "/" + id, "").getStatus()).isEqualTo(404);
    }

    @Test
    void a_template_must_be_complete_and_only_staff_can_make_one() throws Exception {
        var template = "{\"name\": \"M\", \"purpose\": \"GAMING\", \"items\": %s}"
                .formatted(PartFixture.json(List.of("CPU:%d:1".formatted(parts.cpu))));
        assertThat(staff(HttpMethod.POST, "", template).getStatus()).isEqualTo(409);
        assertThat(send(HttpMethod.POST, "/api/v1/admin/build-templates", template, an, "order:read").getStatus())
                .isEqualTo(403);
        assertThat(anonymous("/api/v1/builds").getStatus()).isEqualTo(401);
    }

    private long customer() {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'An', id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                UUID.randomUUID() + "@example.com");
    }

    private int cartLines() {
        return jdbc.queryForObject("select count(*) from cart_item i join cart c on c.id = i.cart_id "
                + "where c.user_id = ?", Integer.class, an);
    }

    private List<String> suggested(String purpose, long budget) throws Exception {
        return JsonPath.read(text(anonymous("/api/v1/builder/suggestions?purpose=" + purpose + "&budget=" + budget)),
                "$[*].name");
    }

    private int save(long user, List<String> items) throws Exception {
        var response = as(user, HttpMethod.POST, "", body("Máy của Nguyễn An", items));
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(201);
        return JsonPath.read(response.getContentAsString(), "$.id");
    }

    private static String body(String name, List<String> items) {
        return "{\"name\": \"%s\", \"items\": %s}".formatted(name, PartFixture.json(items));
    }

    private MockHttpServletResponse staff(HttpMethod method, String path, String body) throws Exception {
        return send(method, "/api/v1/admin/build-templates" + path, body, an, "product:write");
    }

    private MockHttpServletResponse as(long user, HttpMethod method, String path, String body) throws Exception {
        return send(method, "/api/v1/builds" + path, body, user, "none");
    }

    private MockHttpServletResponse send(HttpMethod method, String path, String body, long user, String permission)
            throws Exception {
        return mvc.perform(request(method, path).contentType(MediaType.APPLICATION_JSON).content(body)
                .with(jwt().jwt(token -> token.subject(String.valueOf(user)))
                        .authorities(new SimpleGrantedAuthority(permission)))).andReturn().getResponse();
    }

    private MockHttpServletResponse anonymous(String path) throws Exception {
        return mvc.perform(request(HttpMethod.GET, path)).andReturn().getResponse();
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).as(response.getContentAsString()).isIn(200, 201);
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
