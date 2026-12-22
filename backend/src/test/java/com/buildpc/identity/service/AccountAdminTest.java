package com.buildpc.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import com.buildpc.IntegrationTest;
import com.buildpc.common.outbox.OutboxWorker;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.RoleRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class AccountAdminTest {

    private static final String PASSWORD = "mat-khau-dung-1";

    record Account(long id, String email) {
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired StringRedisTemplate redis;
    @Autowired AppUserRepository users;
    @Autowired RoleRepository roles;
    @Autowired PasswordEncoder passwords;
    @Autowired OutboxWorker outbox;
    @Autowired JsonMapper json;
    @MockitoBean AccountMailer mailer;

    private Account admin;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        redis.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushAll();
            return null;
        });
        admin = newUser("ADMIN");
        adminToken = token(admin);
    }

    @ParameterizedTest
    @CsvSource({"GET, /users", "GET, /access-options", "GET, /users/1", "POST, /users", "PATCH, /users/1",
        "PUT, /users/1/lock", "PUT, /users/1/permissions"})
    void every_endpoint_needs_the_permission(String method, String path) throws Exception {
        for (var role : List.of("CUSTOMER", "SALES", "WAREHOUSE", "TECHNICIAN", "CONTENT")) {
            assertError(call(token(newUser(role)), method, path, body(method, path)), 403, "FORBIDDEN");
        }
        assertError(call(null, method, path, body(method, path)), 401, "UNAUTHENTICATED");
    }

    @Test
    void locking_ends_every_access_at_once_and_unlocking_restores_login() throws Exception {
        var sales = newUser("SALES");
        var session = login(sales);
        assertThat(call(accessToken(session), "GET", "me", null).getStatus()).isEqualTo(200);

        assertThat(lock(adminToken, sales, true).getStatus()).isEqualTo(200);

        assertError(call(accessToken(session), "GET", "me", null), 401, "UNAUTHENTICATED");
        assertError(refresh(session), 401, "SESSION_EXPIRED");
        assertError(login(sales), 403, "ACCOUNT_LOCKED");
        assertThat(actions(sales)).containsExactly("STAFF_LOGIN", "ACCOUNT_LOCKED");

        lock(adminToken, sales, false);
        assertThat(login(sales).getStatus()).isEqualTo(200);
    }

    @Test
    void a_wrong_password_does_not_tell_that_the_account_is_locked() throws Exception {
        var sales = newUser("SALES");
        lock(adminToken, sales, true);
        var response = call(null, "POST", "auth/login", Map.of("email", sales.email(), "password", "sai-mat-khau"));
        assertError(response, 401, "INVALID_CREDENTIALS");
    }

    @Test
    void two_admins_locking_each_other_leave_one_active() throws Exception {
        for (int i = 0; i < 5; i++) {
            var one = newUser("ADMIN");
            var two = newUser("ADMIN");
            var tokenOne = token(one);
            var tokenTwo = token(two);
            var statuses = together(() -> lock(tokenOne, two, true).getStatus(),
                    () -> lock(tokenTwo, one, true).getStatus());

            assertThat(statuses).containsOnlyOnce(200);
            assertThat(List.of(isLocked(one), isLocked(two))).containsExactlyInAnyOrder(true, false);
        }
    }

    @Test
    void nobody_changes_their_own_access() throws Exception {
        assertError(lock(adminToken, admin, true), 409, "OWN_ACCOUNT");
        assertError(update(adminToken, admin, "SALES"), 409, "OWN_ACCOUNT");
        assertError(grant(adminToken, admin, "audit:read"), 409, "OWN_ACCOUNT");
        assertThat(update(adminToken, admin, "ADMIN").getStatus()).isEqualTo(200);
    }

    @Test
    void extra_permission_works_from_the_next_token_and_ends_at_once() throws Exception {
        var sales = newUser("SALES");
        var before = login(sales);
        assertThat(grant(adminToken, sales, "user:manage").getStatus()).isEqualTo(200);

        assertError(call(accessToken(before), "GET", "me", null), 401, "UNAUTHENTICATED");
        var renewed = accessToken(refresh(before));
        assertThat(call(renewed, "GET", "/users", null).getStatus()).isEqualTo(200);

        grant(adminToken, sales);
        assertError(call(renewed, "GET", "/users", null), 401, "UNAUTHENTICATED");
        assertError(call(token(sales), "GET", "/users", null), 403, "FORBIDDEN");
    }

    @Test
    void a_manager_who_is_no_admin_cannot_gain_more_rights() throws Exception {
        var manager = newUser("SALES");
        grant(adminToken, manager, "user:manage");
        var token = token(manager);
        var writer = newUser("CONTENT");

        assertError(lock(token, admin, true), 403, "BEYOND_OWN_RIGHTS");
        assertError(update(token, admin, "SALES"), 403, "BEYOND_OWN_RIGHTS");
        assertError(update(token, writer, "ADMIN"), 403, "BEYOND_OWN_RIGHTS");
        assertError(grant(token, writer, "audit:read"), 403, "BEYOND_OWN_RIGHTS");
        assertError(create(token, UUID.randomUUID() + "@example.com", "ADMIN"), 403, "BEYOND_OWN_RIGHTS");
        assertThat(grant(token, writer, "user:manage").getStatus()).isEqualTo(200);
        assertThat(lock(token, writer, true).getStatus()).isEqualTo(200);
    }

    @Test
    void a_customer_never_holds_extra_permissions() throws Exception {
        var customer = newUser("CUSTOMER");
        assertError(grant(adminToken, customer, "audit:read"), 400, "INVALID_PERMISSION");

        update(adminToken, customer, "SALES");
        assertError(grant(adminToken, customer, "nope:nope"), 400, "INVALID_PERMISSION");
        grant(adminToken, customer, "audit:read");
        update(adminToken, customer, "CUSTOMER");
        var body = text(call(adminToken, "GET", "/users/" + customer.id(), null));
        assertThat(JsonPath.<List<String>>read(body, "$.extraPermissions")).isEmpty();
    }

    @Test
    void new_staff_get_an_invitation_after_the_account_is_saved() throws Exception {
        var email = UUID.randomUUID() + "@example.com";
        var response = create(adminToken, email.toUpperCase(), "WAREHOUSE");
        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(JsonPath.<String>read(text(response), "$.email")).isEqualTo(email);

        while (outbox.runOnce() > 0) {
            Thread.onSpinWait();
        }
        verify(mailer).sendInvitation(email);

        assertError(create(adminToken, email, "SALES"), 409, "EMAIL_TAKEN");
        assertError(create(adminToken, UUID.randomUUID() + "@example.com", "CUSTOMER"), 400, "INVALID_ROLE");
        assertError(create(adminToken, UUID.randomUUID() + "@example.com", "NOPE"), 400, "INVALID_ROLE");
    }

    @Test
    void accounts_are_found_by_text_role_and_state() throws Exception {
        var mark = UUID.randomUUID().toString().substring(0, 8);
        var sales = newUser("SALES", mark + "-a@example.com", "Đỗ 100%_" + mark);
        var customer = newUser("CUSTOMER", mark + "-b@example.com", "Khác");
        lock(adminToken, customer, true);

        assertThat(found("q=" + mark)).containsExactly(customer.email(), sales.email());
        assertThat(found("q={q}", "ĐỖ 100%_" + mark)).containsExactly(sales.email());
        assertThat(found("q=" + mark + "&role=SALES")).containsExactly(sales.email());
        assertThat(found("q=" + mark + "&locked=true")).containsExactly(customer.email());
        assertThat(found("q=" + mark + "&locked=false")).containsExactly(sales.email());
        assertThat(found("q=" + mark + "&size=1&page=1")).containsExactly(sales.email());
        assertThat(found("q={q}", "_" + mark + "-a")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"size=101", "size=0", "page=-1", "role=sai"})
    void wrong_search_values_are_refused(String query) throws Exception {
        assertThat(call(adminToken, "GET", "/users?" + query, null).getStatus()).isEqualTo(400);
    }

    @Test
    void control_characters_in_the_search_are_refused() throws Exception {
        assertThat(call(adminToken, "GET", "/users?q={q}", null, "a\u0000b").getStatus()).isEqualTo(400);
    }

    @Test
    void the_log_keeps_both_values_and_cannot_be_changed() throws Exception {
        var sales = newUser("SALES");
        update(adminToken, sales, "CONTENT");
        update(adminToken, sales, "CONTENT");
        assertThat(actions(sales)).containsExactly("ACCOUNT_UPDATED");

        var entry = jdbc.queryForMap("select actor_email, ip, before_data ->> 'role' as old, "
                + "after_data ->> 'role' as new from audit_log where target_id = ?", Long.toString(sales.id()));
        assertThat(entry).containsEntry("actor_email", admin.email()).containsEntry("ip", "127.0.0.1")
                .containsEntry("old", "SALES").containsEntry("new", "CONTENT");

        for (var sql : List.of("update audit_log set ip = 'x'", "delete from audit_log", "truncate audit_log")) {
            assertThatThrownBy(() -> jdbc.execute(sql)).hasMessageContaining("append-only");
        }
    }

    @Test
    void a_refused_change_leaves_no_entry() throws Exception {
        lock(adminToken, admin, true);
        assertThat(actions(admin)).containsExactly("STAFF_LOGIN");
        assertThat(isLocked(admin)).isFalse();
    }

    private static Object body(String method, String path) {
        if (method.equals("GET")) {
            return null;
        }
        if (path.endsWith("/lock")) {
            return Map.of("locked", true);
        }
        return path.endsWith("/permissions") ? Map.of("permissions", List.of())
                : Map.of("email", "a@example.com", "fullName", "A", "role", "SALES");
    }

    private Account newUser(String role) {
        return newUser(role, UUID.randomUUID() + "@example.com", "Người Thử");
    }

    private Account newUser(String role, String email, String fullName) {
        var user = users.save(new AppUser(email, passwords.encode(PASSWORD), fullName,
                roles.findByCode(role).orElseThrow(), Clock.systemUTC().instant()));
        return new Account(user.getId(), user.getEmail());
    }

    private boolean isLocked(Account account) {
        return users.findById(account.id()).orElseThrow().isLocked();
    }

    private List<String> actions(Account target) {
        return jdbc.queryForList("select action from audit_log where target_id = ? order by id", String.class,
                Long.toString(target.id()));
    }

    private MockHttpServletResponse lock(String token, Account target, boolean locked) throws Exception {
        return call(token, "PUT", "/users/" + target.id() + "/lock", Map.of("locked", locked));
    }

    private MockHttpServletResponse update(String token, Account target, String role) throws Exception {
        return call(token, "PATCH", "/users/" + target.id(), Map.of("fullName", "Người Thử", "role", role));
    }

    private MockHttpServletResponse grant(String token, Account target, String... permissions) throws Exception {
        return call(token, "PUT", "/users/" + target.id() + "/permissions",
                Map.of("permissions", List.of(permissions)));
    }

    private MockHttpServletResponse create(String token, String email, String role) throws Exception {
        return call(token, "POST", "/users", new HashMap<>(Map.of("email", email, "fullName", "Mới", "role", role)));
    }

    private List<String> found(String query, Object... values) throws Exception {
        var response = call(adminToken, "GET", "/users?" + query, null, values);
        return JsonPath.read(text(response), "$.items[*].email");
    }

    private MockHttpServletResponse login(Account account) throws Exception {
        return call(null, "POST", "auth/login", Map.of("email", account.email(), "password", PASSWORD));
    }

    private String token(Account account) throws Exception {
        return accessToken(login(account));
    }

    private static String accessToken(MockHttpServletResponse response) throws Exception {
        return JsonPath.read(text(response), "$.accessToken");
    }

    private MockHttpServletResponse refresh(MockHttpServletResponse login) throws Exception {
        var cookie = new Cookie("refresh_token", login.getCookie("refresh_token").getValue());
        return mvc.perform(request(HttpMethod.POST, "/api/v1/auth/refresh")
                .header("Origin", "http://localhost").cookie(cookie)).andReturn().getResponse();
    }

    private MockHttpServletResponse call(String token, String method, String path, Object body, Object... values)
            throws Exception {
        var url = "/api/v1/" + (path.startsWith("/") ? "admin" + path : path);
        var request = request(HttpMethod.valueOf(method), url, values);
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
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

    @SafeVarargs
    private static <T> List<T> together(Callable<T>... calls) throws Exception {
        try (var pool = Executors.newFixedThreadPool(calls.length)) {
            var results = new ArrayList<T>();
            for (var future : pool.invokeAll(List.of(calls))) {
                results.add(future.get());
            }
            return results;
        }
    }
}
