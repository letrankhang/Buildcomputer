package com.buildpc.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class AuditApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private String actor;

    @BeforeEach
    void setUp() {
        actor = UUID.randomUUID() + "_a@example.com";
        insert("ACCOUNT_LOCKED", "2026-03-01T16:59:59Z", "{\"locked\": false, \"role\": \"SALES\"}",
                "{\"locked\": true, \"role\": \"SALES\"}");
        insert("PERMISSIONS_CHANGED", "2026-03-01T17:00:00Z", "{\"extraPermissions\": []}",
                "{\"extraPermissions\": [\"a:b\", \"c:d\"]}");
        insert("STAFF_LOGIN", "2026-03-03T03:00:00Z", null, null);
    }

    @Test
    void newest_entries_come_first_and_show_only_what_changed() throws Exception {
        var body = text(search("audit:read", "actor=" + actor));
        assertThat(JsonPath.<List<String>>read(body, "$.items[*].action"))
                .containsExactly("STAFF_LOGIN", "PERMISSIONS_CHANGED", "ACCOUNT_LOCKED");
        assertThat(JsonPath.<List<Object>>read(body, "$.items[0].changes")).isEmpty();
        assertThat(JsonPath.<String>read(body, "$.items[1].changes[0].after")).isEqualTo("a:b, c:d");
        assertThat(JsonPath.<Map<String, Object>>read(body, "$.items[1].changes[0]")).doesNotContainKey("before");
        assertThat(JsonPath.<List<String>>read(body, "$.items[2].changes[*].field")).containsExactly("locked");
    }

    @Test
    void entries_are_filtered_by_person_action_and_days_in_vietnam() throws Exception {
        assertThat(actions("&action=STAFF_LOGIN")).containsExactly("STAFF_LOGIN");
        assertThat(actions("&from=2026-03-02")).containsExactly("STAFF_LOGIN", "PERMISSIONS_CHANGED");
        assertThat(actions("&to=2026-03-01")).containsExactly("ACCOUNT_LOCKED");
        assertThat(actions("&from=2026-03-02&to=2026-03-02")).containsExactly("PERMISSIONS_CHANGED");
        assertThat(actions("&size=1&page=1")).containsExactly("PERMISSIONS_CHANGED");
        assertThat(actions("&from=-9999-01-01&to=+99999-01-01")).hasSize(3);
        var wildcard = actor.replace('_', 'x');
        assertThat(JsonPath.<Integer>read(text(search("audit:read", "actor=" + wildcard)), "$.total")).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"user:manage", "order:read"})
    void another_permission_is_not_enough(String permission) throws Exception {
        assertThat(search(permission, "").getStatus()).isEqualTo(403);
        assertThat(mvc.perform(get("/api/v1/admin/audit-logs")).andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    @ParameterizedTest
    @ValueSource(strings = {"size=101", "page=-1", "action=sai", "from=hom-qua"})
    void wrong_filters_are_refused(String query) throws Exception {
        assertThat(search("audit:read", query).getStatus()).isEqualTo(400);
    }

    private void insert(String action, String time, String before, String after) {
        jdbc.update("insert into audit_log (actor_id, actor_email, action, target_type, target_id, target_label, "
                + "before_data, after_data, ip, created_at) "
                + "values (1, ?, ?, 'ACCOUNT', '2', 'b@example.com', ?::jsonb, ?::jsonb, '127.0.0.1', ?)",
                actor, action, before, after, Timestamp.from(Instant.parse(time)));
    }

    private List<String> actions(String filter) throws Exception {
        return JsonPath.read(text(search("audit:read", "actor=" + actor + filter)), "$.items[*].action");
    }

    private MockHttpServletResponse search(String permission, String query) throws Exception {
        return mvc.perform(get("/api/v1/admin/audit-logs?" + query)
                .with(jwt().authorities(new SimpleGrantedAuthority(permission)))).andReturn().getResponse();
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).isEqualTo(200);
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
