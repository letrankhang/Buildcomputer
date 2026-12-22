package com.buildpc.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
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
class ContentApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;

    private final String mark = UUID.randomUUID().toString().substring(0, 8);

    @Test
    void a_draft_is_hidden_until_it_is_published_and_its_html_is_stored_clean() throws Exception {
        var writer = user("CONTENT");
        var draft = article(false, "<h2>Mục</h2><script>alert(1)</script><p onclick=\"x\">Nội dung</p>");
        assertThat(call(writer, "POST", "/admin/articles", draft).getStatus()).isEqualTo(403);
        var saved = call(writer, "POST", "/admin/articles", draft, "content:write");
        assertThat(saved.getStatus()).as(text(saved)).isEqualTo(201);
        assertThat(JsonPath.<String>read(text(saved), "$.content")).isEqualTo("<h2>Mục</h2><p>Nội dung</p>");
        assertThat(jdbc.queryForObject("select content from article where slug = ?", String.class, "bai-viet-" + mark))
                .isEqualTo("<h2>Mục</h2><p>Nội dung</p>");
        int id = JsonPath.read(text(saved), "$.id");
        assertThat(call(null, "GET", "/articles/bai-viet-" + mark, null).getStatus()).isEqualTo(404);
        assertThat(text(call(null, "GET", "/articles?size=100", null))).doesNotContain(mark);

        assertThat(call(writer, "PUT", "/admin/articles/" + id, article(true, "<p>Mới</p>"), "content:write")
                .getStatus()).isEqualTo(200);
        var shown = text(call(null, "GET", "/articles/bai-viet-" + mark, null));
        assertThat(JsonPath.<String>read(shown, "$.content[0].children[0].text")).isEqualTo("Mới");
        assertThat(text(call(null, "GET", "/articles?size=100", null))).contains(mark);
    }

    @Test
    void two_articles_cannot_share_an_address_and_an_article_needs_text() throws Exception {
        var writer = user("CONTENT");
        assertThat(call(writer, "POST", "/admin/articles", article(true, "<p> </p>"), "content:write").getStatus())
                .isEqualTo(400);
        assertThat(call(writer, "POST", "/admin/articles", article(true, "a"), "content:write").getStatus())
                .isEqualTo(201);
        assertThat(call(writer, "POST", "/admin/articles", article(true, "a"), "content:write").getStatus())
                .isEqualTo(409);
    }

    @Test
    void banners_show_only_in_their_time_and_with_an_image() throws Exception {
        for (var banner : List.of(banner("nay", true, "2020-01-01T00:00:00Z", null),
                banner("tat", false, null, null), banner("cu", true, null, "2020-01-01T00:00:00Z"),
                banner("sau", true, "2999-01-01T00:00:00Z", null), banner("khong-anh", true, null, null))) {
            var added = call(user("CONTENT"), "POST", "/admin/banners", banner, "content:write");
            assertThat(added.getStatus()).as(text(added)).isEqualTo(201);
        }
        jdbc.update("update banner set image_key = 'k' where title <> 'khong-anh'");
        assertThat(JsonPath.<List<String>>read(text(call(null, "GET", "/banners", null)), "$[*].title"))
                .contains("nay").doesNotContain("tat", "cu", "sau", "khong-anh");
    }

    @ParameterizedTest
    @CsvSource({"/khuyen-mai, 201", "/, 201", "//evil.example, 400", "/\\evil.example, 400",
            "https://evil.example, 400", "javascript:alert(1), 400"})
    void a_banner_leads_only_to_this_website(String link, int status) throws Exception {
        var banner = banner("a", true, null, null);
        banner.put("link", link);
        assertThat(call(user("CONTENT"), "POST", "/admin/banners", banner, "content:write").getStatus())
                .isEqualTo(status);
    }

    private Map<String, Object> article(boolean published, String content) {
        return Map.of("title", "Bài viết " + mark, "summary", "Tóm tắt", "content", content, "published", published);
    }

    private static Map<String, Object> banner(String title, boolean active, String from, String until) {
        var banner = new HashMap<String, Object>(Map.of("title", title, "link", "/", "position", 1, "active", active));
        banner.put("startsAt", from);
        banner.put("endsAt", until);
        return banner;
    }

    private MockHttpServletResponse call(Long user, String method, String path, Object body, String... permissions)
            throws Exception {
        var call = request(HttpMethod.valueOf(method), "/api/v1" + path);
        if (user != null) {
            call.with(jwt().jwt(token -> token.subject(String.valueOf(user))).authorities(
                    List.copyOf(Arrays.stream(permissions).map(SimpleGrantedAuthority::new).toList())));
        }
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
