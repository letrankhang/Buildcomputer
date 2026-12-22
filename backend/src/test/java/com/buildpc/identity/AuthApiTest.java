package com.buildpc.identity;

import static com.buildpc.ContainersTestConfig.withoutRedis;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import com.buildpc.IntegrationTest;
import com.buildpc.MutableClock;
import com.buildpc.common.outbox.OutboxMessage;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.RoleRepository;
import com.buildpc.identity.service.TokenVersionService;
import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jwt.SignedJWT;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@Import({AuthApiTest.ClockConfig.class, AuthApiTest.ProbeController.class})
@ExtendWith(OutputCaptureExtension.class)
class AuthApiTest {

    private static final String PASSWORD = "mat-khau-dung-1";
    private static final String ORIGIN = "http://localhost";

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockConfig {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock();
        }
    }

    @RestController
    static class ProbeController {
        @GetMapping("/api/v1/probe")
        String open() {
            return "ok";
        }

        @GetMapping("/api/v1/probe/secret")
        @PreAuthorize("hasAuthority('probe:read')")
        String secret() {
            return "ok";
        }
    }

    record Session(String accessToken, String refreshToken) {
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired MutableClock clock;
    @Autowired StringRedisTemplate redis;
    @Autowired AppUserRepository users;
    @Autowired RoleRepository roles;
    @Autowired PasswordEncoder passwords;
    @Autowired TokenVersionService tokenVersions;
    @Autowired JsonMapper json;

    private String email;
    private long userId;

    @BeforeEach
    void setUp() {
        clock.reset();
        redis.execute((org.springframework.data.redis.core.RedisCallback<Void>) connection -> {
            connection.serverCommands().flushAll();
            return null;
        });
        email = newUser("CUSTOMER");
        userId = users.findByEmail(email).orElseThrow().getId();
    }

    @Test
    void login_returns_a_short_signed_token_without_personal_data() throws Exception {
        var response = login("  " + email.toUpperCase() + " ", PASSWORD);

        assertThat(response.getStatus()).isEqualTo(200);
        var jwt = SignedJWT.parse(session(response).accessToken());
        assertThat(jwt.getHeader().getAlgorithm().getName()).isEqualTo("RS256");
        var claims = jwt.getJWTClaimsSet();
        assertThat(claims.getClaims().keySet())
                .containsExactlyInAnyOrder("sub", "role", "permissions", "ver", "iat", "exp");
        assertThat(claims.getSubject()).isEqualTo(Long.toString(userId));
        assertThat(Duration.between(claims.getIssueTime().toInstant(), claims.getExpirationTime().toInstant()))
                .isEqualTo(Duration.ofMinutes(15));
    }

    @ParameterizedTest
    @CsvSource({"CUSTOMER, 1209600", "WAREHOUSE, 43200", "ADMIN, 43200"})
    void session_length_depends_on_customer_or_staff(String role, long seconds) throws Exception {
        var response = login(newUser(role), PASSWORD);

        assertThat(response.getHeader("Set-Cookie")).contains("; HttpOnly", "; Secure", "; SameSite=Strict",
                "; Path=/api/v1/auth;", "; Max-Age=" + seconds + ";");
        var token = session(response).refreshToken();

        clock.advance(Duration.ofSeconds(seconds));
        assertError(refresh(token), 401, "SESSION_EXPIRED");
    }

    @Test
    void session_still_works_just_before_it_expires() throws Exception {
        var token = session(login(email, PASSWORD)).refreshToken();
        clock.advance(Duration.ofDays(14).minusSeconds(1));
        assertThat(refresh(token).getStatus()).isEqualTo(200);
    }

    @Test
    void only_the_hash_of_a_refresh_token_is_stored() throws Exception {
        var token = session(login(email, PASSWORD)).refreshToken();
        var stored = jdbc.queryForObject("select token_hash from refresh_token where user_id = ?", String.class, userId);
        assertThat(stored).matches("[0-9a-f]{64}").doesNotContain(token);
    }

    @Test
    void reusing_a_refresh_token_ends_that_session_only() throws Exception {
        var first = session(login(email, PASSWORD)).refreshToken();
        var otherDevice = session(login(email, PASSWORD)).refreshToken();
        var second = session(refresh(first)).refreshToken();
        assertThat(second).isNotEqualTo(first);

        var reused = refresh(first);
        assertError(reused, 401, "SESSION_EXPIRED");
        assertThat(reused.getHeader("Set-Cookie")).contains("Max-Age=0");
        assertError(refresh(second), 401, "SESSION_EXPIRED");
        assertThat(refresh(otherDevice).getStatus()).isEqualTo(200);
    }

    @Test
    void racing_with_one_token_leaves_no_usable_token() throws Exception {
        for (int round = 0; round < 10; round++) {
            var token = session(login(email, PASSWORD)).refreshToken();
            var responses = inParallel(8, () -> refresh(token));

            var winners = responses.stream().filter(r -> r.getStatus() == 200).toList();
            assertThat(winners).hasSize(1);
            assertThat(refresh(session(winners.getFirst()).refreshToken()).getStatus()).isEqualTo(401);
        }
    }

    @Test
    void refresh_and_logout_without_a_session_are_not_errors() throws Exception {
        assertThat(perform(post("/api/v1/auth/refresh").header("Origin", ORIGIN)).getStatus()).isEqualTo(204);
        assertThat(perform(post("/api/v1/auth/logout").header("Origin", ORIGIN)).getStatus()).isEqualTo(204);
        assertError(refresh("made-up"), 401, "SESSION_EXPIRED");
    }

    @Test
    void logout_ends_the_session() throws Exception {
        var token = session(login(email, PASSWORD)).refreshToken();
        var response = perform(post("/api/v1/auth/logout").header("Origin", ORIGIN).cookie(cookie(token)));
        assertThat(response.getStatus()).isEqualTo(204);
        assertThat(response.getHeader("Set-Cookie")).contains("Max-Age=0", "Path=/api/v1/auth;");
        assertError(refresh(token), 401, "SESSION_EXPIRED");
    }

    @ParameterizedTest
    @ValueSource(strings = {"refresh", "logout"})
    void foreign_or_missing_origin_changes_nothing(String action) throws Exception {
        var token = session(login(email, PASSWORD)).refreshToken();
        var request = "/api/v1/auth/" + action;
        assertError(perform(post(request).cookie(cookie(token))), 403, "ORIGIN_NOT_ALLOWED");
        assertError(perform(post(request).cookie(cookie(token)).header("Origin", "http://localhost.evil.test")),
                403, "ORIGIN_NOT_ALLOWED");
        assertThat(refresh(token).getStatus()).isEqualTo(200);
    }

    @Test
    void revoked_access_token_fails_on_the_next_request() throws Exception {
        var old = session(login(email, PASSWORD));
        assertThat(probe("", old).getStatus()).isEqualTo(200);

        tokenVersions.revokeAccessTokens(userId);

        assertError(probe("", old), 401, "UNAUTHENTICATED");
        assertThat(probe("", session(refresh(old.refreshToken()))).getStatus()).isEqualTo(200);
    }

    @Test
    void everything_but_rate_limits_and_otp_works_without_redis() throws Exception {
        var old = session(login(email, PASSWORD));
        withoutRedis(() -> {
            assertThat(probe("", old).getStatus()).isEqualTo(200);
            tokenVersions.revokeAccessTokens(userId);
            assertError(probe("", old), 401, "UNAUTHENTICATED");
            assertThat(login(email, PASSWORD).getStatus()).isEqualTo(200);
        });
    }

    @Test
    void worker_repairs_a_stale_cached_version() {
        tokenVersions.revokeAccessTokens(userId);
        redis.opsForValue().set("auth:ver:" + userId, "0");
        tokenVersions.handle(new OutboxMessage(1, tokenVersions.eventType(), "{\"userId\":" + userId + "}"));
        assertThat(tokenVersions.current(userId)).hasValue(1);
        assertThat(jdbc.queryForObject("select count(*) from outbox_event where event_type = ? "
                + "and (payload->>'userId')::bigint = ?", Long.class, tokenVersions.eventType(), userId)).isEqualTo(1);
    }

    @Test
    void unknown_email_and_wrong_password_look_the_same() throws Exception {
        var wrong = login(email, "sai-mat-khau-1");
        var unknown = login("khong-co@example.com", "sai-mat-khau-1");
        assertError(wrong, 401, "INVALID_CREDENTIALS");
        assertThat(withoutRequestId(unknown)).isEqualTo(withoutRequestId(wrong));
        assertThat(unknown.getHeader("Set-Cookie")).isNull();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void sixth_attempt_must_wait_whether_or_not_the_account_exists(boolean exists) throws Exception {
        var address = exists ? email : "khong-co@example.com";
        for (int i = 0; i < 5; i++) {
            assertError(login(address, "sai-mat-khau-1"), 401, "INVALID_CREDENTIALS");
        }
        clock.advance(Duration.ofMinutes(14));
        var blocked = login(address, PASSWORD);
        assertError(blocked, 429, "TOO_MANY_REQUESTS");
        assertThat(blocked.getHeader("Retry-After")).isEqualTo("60");

        clock.advance(Duration.ofMinutes(1));
        assertThat(login(address, PASSWORD).getStatus()).isEqualTo(exists ? 200 : 401);
    }

    @Test
    void parallel_guesses_cannot_pass_the_limit() throws Exception {
        var responses = inParallel(20, () -> login(email, "sai-mat-khau-1"));
        assertThat(responses).filteredOn(r -> r.getStatus() == 401).hasSize(5);
        assertThat(responses).filteredOn(r -> r.getStatus() == 429).hasSize(15);
    }

    @Test
    void control_characters_in_the_email_are_refused() throws Exception {
        assertError(login("a\u0000@example.com", PASSWORD), 400, "VALIDATION_FAILED");
    }

    @Test
    void successful_logins_do_not_use_up_attempts() throws Exception {
        for (int i = 0; i < 8; i++) {
            assertThat(login(email, PASSWORD).getStatus()).isEqualTo(200);
        }
    }

    @Test
    void one_address_cannot_try_many_accounts() throws Exception {
        for (int i = 0; i < 30; i++) {
            assertError(login("nguoi-" + i + "@example.com", "sai-mat-khau-1"), 401, "INVALID_CREDENTIALS");
        }
        var blocked = login(email, PASSWORD);
        assertError(blocked, 429, "TOO_MANY_REQUESTS");
        assertThat(blocked.getHeader("Retry-After")).isEqualTo("900");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/probe", "/api/v1/nope", "/api/v1/probe/secret"})
    void api_is_closed_by_default(String url) throws Exception {
        var response = perform(get(url));
        assertError(response, 401, "UNAUTHENTICATED");
        assertThat(response.getHeader("X-Request-Id")).isNotBlank();
        assertError(perform(get(url).header("Authorization", "Bearer broken")), 401, "UNAUTHENTICATED");
    }

    @Test
    void new_auth_endpoints_are_not_public_by_accident() throws Exception {
        assertError(perform(post("/api/v1/auth/something-new")), 401, "UNAUTHENTICATED");
    }

    @Test
    void permission_decides_not_the_role_name() throws Exception {
        var admin = session(login(newUser("ADMIN"), PASSWORD));
        assertError(probe("/secret", admin), 403, "FORBIDDEN");

        jdbc.update("insert into permission (code, name) values ('probe:read', 'Probe')");
        jdbc.update("insert into role_permission select r.id, p.id from role r, permission p "
                + "where r.code = 'CONTENT' and p.code = 'probe:read'");
        try {
            var writer = session(login(newUser("CONTENT"), PASSWORD));
            assertThat(probe("/secret", writer).getStatus()).isEqualTo(200);
        } finally {
            jdbc.update("delete from role_permission where permission_id = "
                    + "(select id from permission where code = 'probe:read')");
            jdbc.update("delete from permission where code = 'probe:read'");
        }
    }

    @Test
    void expired_access_token_is_rejected() throws Exception {
        var session = session(login(email, PASSWORD));
        clock.advance(Duration.ofMinutes(17));
        assertError(probe("", session), 401, "UNAUTHENTICATED");
    }

    @Test
    void passwords_are_stored_with_the_agreed_argon2id_cost() {
        assertThat(users.findByEmail(email).orElseThrow().getPasswordHash())
                .startsWith("$argon2id$v=19$m=19456,t=2,p=1$");
    }

    @Test
    void secrets_never_reach_the_log(CapturedOutput output) throws Exception {
        var session = session(login(email, PASSWORD));
        var next = session(refresh(session.refreshToken()));
        refresh(session.refreshToken());
        login(email, "sai-mat-khau-1");
        perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"\",\"password\":\"" + "x".repeat(129) + "\"}"));
        assertThat(output).contains("Refresh token reused").doesNotContain(PASSWORD, "sai-mat-khau-1", "xxxxxxxxxx",
                session.refreshToken(), next.refreshToken(), session.accessToken(), next.accessToken());
    }

    private String newUser(String role) {
        var address = UUID.randomUUID() + "@example.com";
        users.save(new AppUser(address, passwords.encode(PASSWORD), "Người thử", roles.findByCode(role).orElseThrow(),
                Clock.systemUTC().instant()));
        return address;
    }

    private MockHttpServletResponse login(String address, String password) throws Exception {
        return perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("email", address, "password", password))));
    }

    private MockHttpServletResponse refresh(String token) throws Exception {
        return perform(post("/api/v1/auth/refresh").header("Origin", ORIGIN).cookie(cookie(token)));
    }

    private MockHttpServletResponse probe(String path, Session session) throws Exception {
        return perform(get("/api/v1/probe" + path).header("Authorization", "Bearer " + session.accessToken()));
    }

    private MockHttpServletResponse perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request).andReturn().getResponse();
    }

    private static Cookie cookie(String token) {
        return new Cookie("refresh_token", token);
    }

    private static Session session(MockHttpServletResponse response) throws Exception {
        assertThat(response.getStatus()).isEqualTo(200);
        return new Session(JsonPath.read(response.getContentAsString(), "$.accessToken"),
                response.getCookie("refresh_token").getValue());
    }

    private static void assertError(MockHttpServletResponse response, int status, String code) throws Exception {
        assertThat(response.getStatus()).isEqualTo(status);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        String actual = JsonPath.read(response.getContentAsString(StandardCharsets.UTF_8), "$.code");
        assertThat(actual).isEqualTo(code);
    }

    private static String withoutRequestId(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8).replaceAll("\"requestId\":\"[^\"]*\"", "");
    }

    private static <T> List<T> inParallel(int times, Callable<T> call) throws Exception {
        try (var pool = Executors.newFixedThreadPool(times)) {
            var results = new ArrayList<T>();
            for (Future<T> future : pool.invokeAll(java.util.Collections.nCopies(times, call))) {
                results.add(future.get());
            }
            return results;
        }
    }
}
