package com.buildpc.marketing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.buildpc.common.mail.Mailer;
import com.buildpc.marketing.service.CampaignService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class CampaignTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;
    @Autowired CampaignService campaigns;
    @MockitoBean Mailer mailer;

    private long admin;
    private long first;
    private long second;
    private long id;

    @BeforeEach
    void setUp() throws Exception {
        admin = user("ADMIN");
        first = subscriber();
        second = subscriber();
        assertThat(call(admin, "POST", "/admin/campaigns", Map.of("subject", "Giảm giá", "content", "Cuối tuần"),
                "campaign:send").getStatus()).isEqualTo(201);
        id = jdbc.queryForObject("select max(id) from email_campaign", Long.class);
    }

    @AfterEach
    void tearDown() {
        for (var table : List.of("email_delivery", "email_campaign", "marketing_consent")) {
            jdbc.update("delete from " + table);
        }
        jdbc.update("delete from outbox_event where event_type = 'campaign.batch'");
    }

    @Test
    void only_customers_who_agreed_get_the_mail_and_only_once() throws Exception {
        user("CUSTOMER");
        start();
        campaigns.sendBatch(id);
        campaigns.sendBatch(id);
        verify(mailer, times(2)).send(any(), eq("[QC] Giảm giá"), contains("/huy-nhan-tin?ma="));
        verify(mailer).send(eq(email(first)), any(), contains(token(first)));
        assertThat(status()).isEqualTo("DONE");
        assertThat(call(admin, "POST", "/admin/campaigns/" + id + "/send", null, "campaign:send").getStatus())
                .isEqualTo(409);
    }

    @Test
    void a_customer_who_unsubscribed_gets_nothing_more() throws Exception {
        start();
        for (int time = 0; time < 2; time++) {
            assertThat(call(null, "POST", "/marketing/unsubscribe", Map.of("token", token(first))).getStatus())
                    .isEqualTo(204);
        }
        assertThat(call(null, "POST", "/marketing/unsubscribe", Map.of("token", UUID.randomUUID())).getStatus())
                .isEqualTo(404);
        assertThat(call(second, "PUT", "/marketing/consent", Map.of("subscribed", false)).getStatus()).isEqualTo(204);
        assertThat(text(call(second, "GET", "/marketing/consent", null))).isEqualTo("{\"subscribed\":false}");
        campaigns.sendBatch(id);
        verify(mailer, never()).send(any(), any(), any());
        assertThat(status()).isEqualTo("DONE");
    }

    @Test
    void one_wrong_address_does_not_stop_the_others_and_is_given_up() throws Exception {
        doThrow(new IllegalStateException("rejected")).when(mailer).send(eq(email(first)), any(), any());
        start();
        campaigns.sendBatch(id);
        verify(mailer).send(eq(email(second)), any(), any());
        for (int time = 0; time < 2; time++) {
            assertThatThrownBy(() -> campaigns.sendBatch(id)).isInstanceOf(IllegalStateException.class);
        }
        campaigns.sendBatch(id);
        verify(mailer, times(3)).send(eq(email(first)), any(), any());
        assertThat(status()).isEqualTo("DONE");
    }

    @Test
    void a_stopped_campaign_goes_on_with_the_customers_who_are_left() throws Exception {
        start();
        assertThat(call(admin, "POST", "/admin/campaigns/" + id + "/stop", null, "campaign:send").getStatus())
                .isEqualTo(204);
        campaigns.sendBatch(id);
        verify(mailer, never()).send(any(), any(), any());
        start();
        campaigns.sendBatch(id);
        verify(mailer, times(2)).send(any(), any(), any());
    }

    @Test
    void a_test_mail_goes_only_to_the_person_who_asked() throws Exception {
        assertThat(call(admin, "POST", "/admin/campaigns/" + id + "/test", null, "campaign:send").getStatus())
                .isEqualTo(204);
        verify(mailer).send(eq(email(admin)), any(), any());
        assertThat(status()).isEqualTo("DRAFT");
    }

    private void start() throws Exception {
        assertThat(call(admin, "POST", "/admin/campaigns/" + id + "/send", null, "campaign:send").getStatus())
                .isEqualTo(202);
    }

    private long subscriber() throws Exception {
        var user = user("CUSTOMER");
        assertThat(call(user, "PUT", "/marketing/consent", Map.of("subscribed", true)).getStatus()).isEqualTo(204);
        return user;
    }

    private String status() {
        return jdbc.queryForObject("select status from email_campaign where id = ?", String.class, id);
    }

    private String token(long user) {
        return jdbc.queryForObject("select token from marketing_consent where user_id = ?", String.class, user);
    }

    private String email(long user) {
        return jdbc.queryForObject("select email from app_user where id = ?", String.class, user);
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
