package com.buildpc.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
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
class ChatApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private long an;
    private long binh;
    private long seller;
    private long otherSeller;

    @BeforeEach
    void setUp() {
        jdbc.update("delete from chat_message");
        jdbc.update("delete from chat_conversation");
        an = account("Nguyễn An");
        binh = account("Trần Bình");
        seller = account("Bán hàng Một");
        otherSeller = account("Bán hàng Hai");
    }

    @Test
    void a_question_is_answered_and_both_sides_see_the_history() throws Exception {
        ask(an, "RAM này có hợp mainboard không?");
        var waiting = text(staff(seller, HttpMethod.GET, "?waiting=true", null));
        assertThat(JsonPath.<String>read(waiting, "$.items[0].customerName")).isEqualTo("Nguyễn An");
        assertThat(JsonPath.<String>read(waiting, "$.items[0].lastMessage")).startsWith("RAM này");
        int chat = JsonPath.read(waiting, "$.items[0].id");

        text(staff(seller, HttpMethod.POST, "/" + chat + "/messages", message(UUID.randomUUID(), "Có, bạn nhé")));
        var mine = mine(an);
        assertThat(JsonPath.<List<Boolean>>read(mine, "$.messages[*].fromShop")).containsExactly(false, true);
        assertThat(JsonPath.<Integer>read(mine, "$.unread")).isEqualTo(1);
        assertThat(mine).doesNotContain("author", "@example.com");
        assertThat(JsonPath.<Integer>read(text(staff(seller, HttpMethod.GET, "?waiting=true", null)), "$.total")).isZero();

        int last = JsonPath.read(mine, "$.messages[1].id");
        assertThat(customer(an, HttpMethod.POST, "/read", "{\"messageId\": %d}".formatted(last)).getStatus())
                .isEqualTo(204);
        assertThat(JsonPath.<Integer>read(mine(an), "$.unread")).isZero();
    }

    @Test
    void a_message_sent_again_after_a_lost_answer_is_kept_once() throws Exception {
        var key = UUID.randomUUID();
        var first = text(customer(an, HttpMethod.POST, "/messages", message(key, "Còn hàng không?")));
        var again = text(customer(an, HttpMethod.POST, "/messages", message(key, "Còn hàng không?")));
        assertThat(again).isEqualTo(first);
        assertThat(JsonPath.<List<Object>>read(mine(an), "$.messages")).hasSize(1);
    }

    @Test
    void customers_only_ever_see_their_own_messages() throws Exception {
        ask(an, "Tin của An");
        assertThat(JsonPath.<List<Object>>read(mine(binh), "$.messages")).isEmpty();
        int message = JsonPath.read(mine(an), "$.messages[0].id");
        ask(binh, "Tin của Bình");
        customer(binh, HttpMethod.POST, "/read", "{\"messageId\": %d}".formatted(message));
        assertThat(jdbc.queryForObject("select customer_read_id from chat_conversation where user_id = ?", Long.class,
                binh)).isZero();
        assertThat(mvc.perform(get("/api/v1/chat/messages")).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(get("/api/v1/admin/chats").with(jwt().jwt(token -> token.subject("" + an))))
                .andReturn().getResponse().getStatus()).isEqualTo(403);
        assertThat(staff(seller, HttpMethod.GET, "/999999999", null).getStatus()).isEqualTo(404);
    }

    @Test
    void one_employee_answers_a_customer_until_another_takes_over() throws Exception {
        ask(an, "Tư vấn giúp mình");
        int chat = JsonPath.read(text(staff(seller, HttpMethod.GET, "", null)), "$.items[0].id");
        text(staff(seller, HttpMethod.POST, "/" + chat + "/messages", message(UUID.randomUUID(), "Chào bạn")));
        var refused = staff(otherSeller, HttpMethod.POST, "/" + chat + "/messages",
                message(UUID.randomUUID(), "Chào bạn"));
        assertThat(refused.getStatus()).isEqualTo(409);
        assertThat(refused.getContentAsString(StandardCharsets.UTF_8)).contains("CHAT_TAKEN", email(seller));
        assertThat(staff(otherSeller, HttpMethod.POST, "/" + chat + "/take", null).getStatus()).isEqualTo(204);
        text(staff(otherSeller, HttpMethod.POST, "/" + chat + "/messages", message(UUID.randomUUID(), "Tôi thay ca")));
        var detail = text(staff(seller, HttpMethod.GET, "/" + chat, null));
        assertThat(JsonPath.<String>read(detail, "$.chat.assignee")).isEqualTo(email(otherSeller));
        assertThat(JsonPath.<Boolean>read(detail, "$.chat.mine")).isFalse();
        assertThat(JsonPath.<List<String>>read(detail, "$.thread.messages[*].content"))
                .containsExactly("Tư vấn giúp mình", "Chào bạn", "Tôi thay ca");
    }

    @Test
    void older_messages_can_be_asked_for() throws Exception {
        for (var text : List.of("một", "hai", "ba")) {
            ask(an, text);
        }
        var latest = text(customer(an, HttpMethod.GET, "/messages?size=2", null));
        assertThat(JsonPath.<List<String>>read(latest, "$.messages[*].content")).containsExactly("hai", "ba");
        assertThat(JsonPath.<Boolean>read(latest, "$.hasOlder")).isTrue();
        assertThat(JsonPath.<Boolean>read(mine(an), "$.hasOlder")).isFalse();
    }

    @Test
    void empty_and_endless_messages_are_refused() throws Exception {
        for (var content : List.of("   ", "x".repeat(2001))) {
            assertThat(customer(an, HttpMethod.POST, "/messages", message(UUID.randomUUID(), content)).getStatus())
                    .isEqualTo(400);
        }
    }

    @Test
    void another_website_cannot_open_the_live_connection() throws Exception {
        var refused = mvc.perform(get("/api/v1/chat").header("Origin", "https://evil.example")
                .header("Upgrade", "websocket").header("Connection", "Upgrade")).andReturn().getResponse();
        assertThat(refused.getStatus()).isEqualTo(403);
    }

    private void ask(long user, String content) throws Exception {
        text(customer(user, HttpMethod.POST, "/messages", message(UUID.randomUUID(), content)));
    }

    private String mine(long user) throws Exception {
        return text(customer(user, HttpMethod.GET, "/messages", null));
    }

    private MockHttpServletResponse customer(long user, HttpMethod method, String path, String body) throws Exception {
        return call(user, method, "/api/v1/chat" + path, body);
    }

    private MockHttpServletResponse staff(long user, HttpMethod method, String path, String body) throws Exception {
        return call(user, method, "/api/v1/admin/chats" + path, body, "chat:reply");
    }

    private MockHttpServletResponse call(long user, HttpMethod method, String path, String body, String... permissions)
            throws Exception {
        var request = request(method, path).with(jwt().jwt(token -> token.subject("" + user))
                .authorities(List.of(permissions).stream().map(SimpleGrantedAuthority::new).toArray(
                        SimpleGrantedAuthority[]::new)));
        return mvc.perform(body == null ? request : request.contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse();
    }

    private static String message(UUID key, String content) {
        return "{\"clientKey\": \"%s\", \"content\": \"%s\"}".formatted(key, content);
    }

    private static String text(MockHttpServletResponse response) throws Exception {
        var text = response.getContentAsString(StandardCharsets.UTF_8);
        assertThat(response.getStatus()).as(text).isEqualTo(200);
        return text;
    }

    private String email(long user) {
        return jdbc.queryForObject("select email from app_user where id = ?", String.class, user);
    }

    private long account(String name) {
        return jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', ?, id, now() from role where code = 'CUSTOMER' returning id", Long.class,
                UUID.randomUUID() + "@example.com", name);
    }
}
