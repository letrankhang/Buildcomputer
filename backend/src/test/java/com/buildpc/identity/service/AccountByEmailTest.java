package com.buildpc.identity.service;

import static com.buildpc.ContainersTestConfig.withoutRedis;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import com.buildpc.IntegrationTest;
import com.buildpc.MutableClock;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.repository.AppUserRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@Import(AccountByEmailTest.Config.class)
@ExtendWith(OutputCaptureExtension.class)
class AccountByEmailTest {

    private static final String PASSWORD = "mat-khau-rieng-1";
    private static final String NEW_PASSWORD = "mat-khau-rieng-2";

    record Sent(OtpPurpose purpose, String recipient, String code, boolean inTransaction) {
    }

    static class Mailbox implements AccountMailer {
        final BlockingQueue<Sent> messages = new LinkedBlockingQueue<>();
        volatile boolean broken;

        @Override
        public void send(OtpPurpose purpose, String recipient, String code) {
            if (broken) {
                throw new MailSendException("down");
            }
            messages.add(new Sent(purpose, recipient, code,
                    TransactionSynchronizationManager.isActualTransactionActive()));
        }

        @Override
        public void sendInvitation(String recipient) {
            throw new UnsupportedOperationException();
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Config {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock();
        }

        @Bean
        @Primary
        Mailbox mailbox() {
            return new Mailbox();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired MutableClock clock;
    @Autowired Mailbox mailbox;
    @Autowired StringRedisTemplate redis;
    @Autowired JdbcTemplate jdbc;
    @Autowired AppUserRepository users;
    @Autowired JsonMapper json;

    private String email;

    @BeforeEach
    void setUp() {
        clock.reset();
        mailbox.messages.clear();
        mailbox.broken = false;
        redis.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushAll();
            return null;
        });
        email = UUID.randomUUID() + "@example.com";
    }

    @Test
    void customer_registers_with_the_code_from_the_mail() throws Exception {
        assertThat(register(email).getStatus()).isEqualTo(204);
        assertThat(users.existsByEmail(email)).isFalse();
        var sent = nextMail();
        assertThat(sent.recipient()).isEqualTo(email);
        assertThat(sent.purpose()).isEqualTo(OtpPurpose.REGISTER);
        assertThat(sent.code()).matches("[0-9]{6}");
        assertThat(sent.inTransaction()).isFalse();

        var response = confirm(email, sent.code());
        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getCookie("refresh_token").getMaxAge()).isEqualTo(14 * 24 * 3600);
        assertThat(jdbc.queryForMap("select r.code, u.full_name, u.privacy_accepted_at is not null as accepted "
                + "from app_user u join role r on r.id = u.role_id where u.email = ?", email))
                .containsEntry("code", "CUSTOMER").containsEntry("full_name", "Người Mới")
                .containsEntry("accepted", true);
        assertThat(login(email, PASSWORD).getStatus()).isEqualTo(200);
    }

    @Test
    void taken_email_is_reported_at_once_without_a_mail() throws Exception {
        newCustomer();
        var response = register(email.toUpperCase());
        assertError(response, 409, "EMAIL_TAKEN");
        assertThat(mailbox.messages).isEmpty();
    }

    @Test
    void confirming_without_the_code_does_not_tell_whether_the_account_exists() throws Exception {
        newCustomer();
        assertError(confirm(email, "123456"), 400, "OTP_INVALID");
        assertError(confirm(UUID.randomUUID() + "@example.com", "123456"), 400, "OTP_INVALID");
    }

    @Test
    void database_errors_do_not_print_customer_data(CapturedOutput output) throws Exception {
        newCustomer();
        var user = users.findByEmail(email).orElseThrow();
        var copy = new AppUser(email, "hash", "Trùng", user.getRole(), clock.instant());
        assertThatThrownBy(() -> users.saveAndFlush(copy)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(output).contains("duplicate key").doesNotContain("(" + email + ")");
    }

    @Test
    void confirming_twice_at_once_creates_one_account() throws Exception {
        register(email);
        var code = nextMail().code();
        var responses = inParallel(6, () -> confirm(email, code));
        assertThat(responses).filteredOn(r -> r.getStatus() == 200).hasSize(1);
        assertThat(responses).filteredOn(r -> r.getStatus() >= 500).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from app_user where email = ?", Long.class, email)).isOne();
    }

    @ParameterizedTest
    @CsvSource({
        "password, 123456789, 10 đến 128",
        "password, 1Q2w3e4r5t, quá phổ biến",
        "password, MatKhau123456, quá phổ biến",
        "email, khong-phai-email, Email chưa đúng",
        "email, khách@example.com, Email chưa đúng",
        "fullName, 'a\u0000b', không hợp lệ",
        "fullName, ' ', Nhập họ tên",
        "acceptPrivacy, false, đồng ý",
    })
    void wrong_field_is_named_with_a_reason(String field, String value, String reason) throws Exception {
        var form = form(email);
        form.put(field, value);
        var response = send("/register", form);
        assertError(response, 400, "VALIDATION_FAILED");
        var body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(JsonPath.<List<String>>read(body, "$.errors[*].field")).containsOnly(field);
        assertThat(JsonPath.<String>read(body, "$.errors[0].message")).contains(reason);
        assertThat(mailbox.messages).isEmpty();
    }

    @Test
    void password_may_have_128_characters_but_not_129() throws Exception {
        var form = form(email);
        form.put("password", "a1".repeat(64) + "x");
        assertError(send("/register", form), 400, "VALIDATION_FAILED");
        form.put("password", "a1".repeat(64));
        assertThat(send("/register", form).getStatus()).isEqualTo(204);
    }

    @Test
    void redis_holds_no_plain_code_and_forgets_it_within_five_minutes() throws Exception {
        register(email);
        var code = nextMail().code();
        var keys = redis.keys("otp:*");
        assertThat(keys).singleElement().satisfies(key -> {
            assertThat(key).doesNotContain(email);
            assertThat(redis.<String, String>opsForHash().entries(key).get("mac"))
                    .matches("[0-9a-f]{64}").doesNotContain(code);
            assertThat(redis.getExpire(key)).isBetween(1L, 300L);
        });
    }

    @Test
    void five_wrong_codes_cancel_the_right_one() throws Exception {
        register(email);
        var code = nextMail().code();
        var responses = inParallel(5, () -> confirm(email, other(code)));
        assertThat(responses).allMatch(r -> r.getStatus() == 400);
        assertError(confirm(email, code), 400, "OTP_INVALID");
    }

    @Test
    void four_wrong_codes_still_allow_the_right_one() throws Exception {
        register(email);
        var code = nextMail().code();
        for (int i = 0; i < 4; i++) {
            assertError(confirm(email, other(code)), 400, "OTP_INVALID");
        }
        assertThat(confirm(email, code).getStatus()).isEqualTo(200);
    }

    @Test
    void new_code_needs_a_minute_and_replaces_the_old_one() throws Exception {
        register(email);
        var first = nextMail().code();
        clock.advance(Duration.ofSeconds(45));
        var early = register(email);
        assertError(early, 429, "TOO_MANY_REQUESTS");
        assertThat(early.getHeader("Retry-After")).isEqualTo("15");
        assertThat(early.getContentAsString(StandardCharsets.UTF_8)).contains("15 giây");

        clock.advance(Duration.ofSeconds(15));
        assertThat(register(email).getStatus()).isEqualTo(204);
        var second = nextMail().code();
        if (!first.equals(second)) {
            assertError(confirm(email, first), 400, "OTP_INVALID");
        }
        assertThat(confirm(email, second).getStatus()).isEqualTo(200);
    }

    @Test
    void one_recipient_gets_at_most_five_codes_an_hour() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(register(email).getStatus()).isEqualTo(204);
            clock.advance(Duration.ofSeconds(60));
        }
        var blocked = register(email);
        assertError(blocked, 429, "TOO_MANY_REQUESTS");
        assertThat(blocked.getHeader("Retry-After")).isEqualTo("3300");
    }

    @Test
    void one_address_can_check_at_most_twenty_emails_an_hour() throws Exception {
        newCustomer();
        for (int i = 0; i < 19; i++) {
            assertError(register(email), 409, "EMAIL_TAKEN");
        }
        assertError(register(email), 429, "TOO_MANY_REQUESTS");
    }

    @Test
    void codes_are_paused_while_redis_or_mail_is_down() throws Exception {
        withoutRedis(() -> {
            assertError(register(email), 503, "OTP_UNAVAILABLE");
            assertError(forgot(email), 503, "OTP_UNAVAILABLE");
        });
        mailbox.broken = true;
        clock.advance(Duration.ofMinutes(2));
        assertError(register(email), 503, "OTP_UNAVAILABLE");
    }

    @Test
    void forgot_password_does_not_tell_whether_the_account_exists() throws Exception {
        newCustomer();
        var unknown = UUID.randomUUID() + "@example.com";
        for (var address : List.of(unknown, email)) {
            var response = forgot(address);
            assertThat(response.getStatus()).isEqualTo(204);
            assertThat(response.getContentAsString()).isEmpty();
            assertError(forgot(address), 429, "TOO_MANY_REQUESTS");
        }
        assertThat(nextMail().recipient()).isEqualTo(email);
        assertThat(mailbox.messages.poll(300, TimeUnit.MILLISECONDS)).isNull();
    }

    @Test
    void reset_replaces_the_password_and_ends_every_session() throws Exception {
        var registered = newCustomer();
        var otherDevice = login(email, PASSWORD);
        for (int i = 0; i < 5; i++) {
            assertError(login(email, "sai-mat-khau-1"), 401, "INVALID_CREDENTIALS");
        }
        assertError(login(email, PASSWORD), 429, "TOO_MANY_REQUESTS");

        forgot(email);
        var sent = nextMail();
        assertThat(sent.purpose()).isEqualTo(OtpPurpose.RESET_PASSWORD);
        assertError(reset(other(sent.code())), 400, "OTP_INVALID");
        assertThat(reset(sent.code()).getStatus()).isEqualTo(204);
        assertError(reset(sent.code()), 400, "OTP_INVALID");

        for (var old : List.of(registered, otherDevice)) {
            String accessToken = JsonPath.read(old.getContentAsString(), "$.accessToken");
            assertError(mvc.perform(get("/api/v1/nope").header("Authorization", "Bearer " + accessToken))
                    .andReturn().getResponse(), 401, "UNAUTHENTICATED");
            var cookie = new Cookie("refresh_token", old.getCookie("refresh_token").getValue());
            assertError(mvc.perform(post("/api/v1/auth/refresh").header("Origin", "http://localhost").cookie(cookie))
                    .andReturn().getResponse(), 401, "SESSION_EXPIRED");
        }
        var renewed = login(email, NEW_PASSWORD);
        assertThat(renewed.getStatus()).isEqualTo(200);
        String accessToken = JsonPath.read(renewed.getContentAsString(), "$.accessToken");
        assertError(mvc.perform(get("/api/v1/nope").header("Authorization", "Bearer " + accessToken))
                .andReturn().getResponse(), 404, "NOT_FOUND");
        assertError(login(email, PASSWORD), 401, "INVALID_CREDENTIALS");
    }

    @Test
    void code_for_one_purpose_does_not_work_for_another() throws Exception {
        register(email);
        assertError(reset(nextMail().code()), 400, "OTP_INVALID");
    }

    private MockHttpServletResponse newCustomer() throws Exception {
        register(email);
        var response = confirm(email, nextMail().code());
        assertThat(response.getStatus()).isEqualTo(200);
        clock.advance(Duration.ofSeconds(60));
        return response;
    }

    private Sent nextMail() throws InterruptedException {
        var sent = mailbox.messages.poll(5, TimeUnit.SECONDS);
        assertThat(sent).isNotNull();
        return sent;
    }

    private static String other(String code) {
        return code.equals("000000") ? "000001" : "000000";
    }

    private static Map<String, Object> form(String address) {
        return new HashMap<>(Map.of("fullName", " Người Mới ", "email", address, "password", PASSWORD,
                "acceptPrivacy", true));
    }

    private MockHttpServletResponse register(String address) throws Exception {
        return send("/register", form(address));
    }

    private MockHttpServletResponse confirm(String address, String code) throws Exception {
        return send("/register/confirm", Map.of("form", form(address), "code", code));
    }

    private MockHttpServletResponse forgot(String address) throws Exception {
        return send("/password/forgot", Map.of("email", address));
    }

    private MockHttpServletResponse reset(String code) throws Exception {
        return send("/password/reset", Map.of("email", email, "code", code, "password", NEW_PASSWORD));
    }

    private MockHttpServletResponse login(String address, String password) throws Exception {
        return send("/login", Map.of("email", address, "password", password));
    }

    private MockHttpServletResponse send(String path, Object body) throws Exception {
        return mvc.perform(post("/api/v1/auth" + path).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body))).andReturn().getResponse();
    }

    private static void assertError(MockHttpServletResponse response, int status, String code) throws Exception {
        var body = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(body).isEqualTo(status);
        assertThat(JsonPath.<String>read(body, "$.code")).isEqualTo(code);
    }

    private static <T> List<T> inParallel(int times, Callable<T> call) throws Exception {
        try (var pool = Executors.newFixedThreadPool(times)) {
            var results = new ArrayList<T>();
            for (var future : pool.invokeAll(java.util.Collections.nCopies(times, call))) {
                results.add(future.get());
            }
            return results;
        }
    }
}
