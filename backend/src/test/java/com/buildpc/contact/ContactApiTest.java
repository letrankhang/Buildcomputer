package com.buildpc.contact;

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
class ContactApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;

    @Test
    void a_message_waits_until_staff_handle_it_once() throws Exception {
        assertThat(call(null, "POST", "/contact", message("", "")).getStatus()).isEqualTo(204);
        var admin = user("ADMIN");
        assertThat(call(admin, "GET", "/admin/contacts", null).getStatus()).isEqualTo(403);
        var list = text(call(admin, "GET", "/admin/contacts", null, "contact:manage"));
        assertThat(JsonPath.<String>read(list, "$.items[0].content")).isEqualTo("Cần tư vấn");
        var path = "/admin/contacts/" + JsonPath.read(list, "$.items[0].id") + "/handled";
        assertThat(call(admin, "POST", path, Map.of("note", "Đã gọi"), "contact:manage").getStatus()).isEqualTo(204);
        assertThat(call(admin, "POST", path, Map.of("note", ""), "contact:manage").getStatus()).isEqualTo(409);
        var handled = text(call(admin, "GET", "/admin/contacts?handled=true", null, "contact:manage"));
        assertThat(JsonPath.<String>read(handled, "$.items[0].note")).isEqualTo("Đã gọi");
    }

    @ParameterizedTest
    @CsvSource({"email, sai", "phone, abc", "name, ' '", "content, ' '"})
    void a_message_needs_a_way_to_answer_it(String field, String value) throws Exception {
        var response = call(null, "POST", "/contact", message(field, value));
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(JsonPath.<String>read(text(response), "$.errors[0].field")).isEqualTo(field);
    }

    private static Map<String, Object> message(String field, String value) {
        var message = new HashMap<String, Object>(Map.of("name", "An", "email", "an@example.com", "phone", "",
                "content", "Cần tư vấn"));
        if (!field.isEmpty()) {
            message.put(field, value);
        }
        return message;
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
