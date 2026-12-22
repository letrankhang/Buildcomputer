package com.buildpc.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import com.buildpc.IntegrationTest;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.RoleRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class MeApiTest {

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired RoleRepository roles;
    @Autowired JsonMapper json;

    private long me;

    @BeforeEach
    void setUp() {
        me = newUser();
    }

    @Test
    void profile_shows_and_saves_only_my_data() throws Exception {
        var stranger = newUser();
        var saved = call(me, "PATCH", "", Map.of("fullName", " Lê An ", "phone", "+84 912.345-678"));
        assertThat(saved.getStatus()).isEqualTo(200);

        var body = body(call(me, "GET", "", null));
        assertThat(JsonPath.<String>read(body, "$.fullName")).isEqualTo("Lê An");
        assertThat(JsonPath.<String>read(body, "$.phone")).isEqualTo("0912345678");
        assertThat(JsonPath.<String>read(body, "$.email")).contains("@example.com");
        assertThat(JsonPath.<String>read(body(call(stranger, "GET", "", null)), "$.fullName")).isEqualTo("Cũ");
    }

    @Test
    void phone_can_be_removed_from_the_profile() throws Exception {
        call(me, "PATCH", "", Map.of("fullName", "An", "phone", "0912345678"));
        call(me, "PATCH", "", Map.of("fullName", "An"));
        assertThat(JsonPath.<String>read(body(call(me, "GET", "", null)), "$.phone")).isNull();
    }

    @ParameterizedTest
    @CsvSource({"phone, 12345", "phone, 0912345678901", "phone, 0912abc678", "recipient, ' '", "ward, ''",
        "street, 'a\u0000b'"})
    void wrong_address_field_is_named(String field, String value) throws Exception {
        var address = address("Nhà", false);
        address.put(field, value);
        var response = call(me, "POST", "/addresses", address);
        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(JsonPath.<List<String>>read(body(response), "$.errors[*].field")).containsOnly(field);
    }

    @Test
    void one_address_is_always_the_default() throws Exception {
        var first = add("Một", false);
        assertThat(defaults()).containsExactly("Một");

        var second = add("Hai", true);
        assertThat(defaults()).containsExactly("Hai");

        call(me, "PUT", "/addresses/" + second, address("Hai sửa", false));
        assertThat(defaults()).containsExactly("Hai sửa");

        call(me, "PUT", "/addresses/" + first, address("Một", true));
        assertThat(defaults()).containsExactly("Một");

        assertThat(call(me, "DELETE", "/addresses/" + first, null).getStatus()).isEqualTo(204);
        assertThat(defaults()).containsExactly("Hai sửa");
        call(me, "DELETE", "/addresses/" + second, null);
        assertThat(names("$[*].recipient")).isEmpty();
    }

    @Test
    void parallel_requests_keep_one_default_and_the_limit() throws Exception {
        var statuses = inParallel(24, () -> call(me, "POST", "/addresses", address("Nhà", true)).getStatus());
        assertThat(statuses).filteredOn(status -> status == 201).hasSize(20);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(4);
        assertThat(defaults()).hasSize(1);
        assertThat(names("$[*].recipient")).hasSize(20);
    }

    @Test
    void address_of_someone_else_does_not_exist_for_me() throws Exception {
        var mine = add("Nhà tôi", false);
        var stranger = newUser();
        for (var method : List.of("PUT", "DELETE")) {
            var response = call(stranger, method, "/addresses/" + mine, address("Chiếm", true));
            assertThat(response.getStatus()).isEqualTo(404);
            assertThat(JsonPath.<String>read(body(response), "$.code")).isEqualTo("ADDRESS_NOT_FOUND");
        }
        assertThat(body(call(stranger, "GET", "/addresses", null))).isEqualTo("[]");
        assertThat(defaults()).containsExactly("Nhà tôi");
    }

    @ParameterizedTest
    @CsvSource({"GET, ''", "PATCH, ''", "GET, /addresses", "POST, /addresses", "DELETE, /addresses/1"})
    void login_is_required(String method, String path) throws Exception {
        var response = mvc.perform(request(HttpMethod.valueOf(method), "/api/v1/me" + path)).andReturn();
        assertThat(response.getResponse().getStatus()).isEqualTo(401);
    }

    private long newUser() {
        return users.save(new AppUser(UUID.randomUUID() + "@example.com", "x", "Cũ",
                roles.findByCode("CUSTOMER").orElseThrow(), Clock.systemUTC().instant())).getId();
    }

    private static Map<String, Object> address(String recipient, boolean makeDefault) {
        return new HashMap<>(Map.of("recipient", recipient, "phone", "0912345678", "province", "HA_NOI",
                "ward", "Phường Hoàn Kiếm", "street", "1 Tràng Tiền", "makeDefault", makeDefault));
    }

    private Integer add(String recipient, boolean makeDefault) throws Exception {
        var response = call(me, "POST", "/addresses", address(recipient, makeDefault));
        assertThat(response.getStatus()).isEqualTo(201);
        return JsonPath.read(body(response), "$.id");
    }

    private List<String> defaults() throws Exception {
        return names("$[?(@.isDefault == true)].recipient");
    }

    private List<String> names(String path) throws Exception {
        return JsonPath.read(body(call(me, "GET", "/addresses", null)), path);
    }

    private MockHttpServletResponse call(long userId, String method, String path, Object body) throws Exception {
        var request = request(HttpMethod.valueOf(method), "/api/v1/me" + path)
                .with(jwt().jwt(token -> token.subject(Long.toString(userId))));
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        }
        return mvc.perform(request).andReturn().getResponse();
    }

    private static String body(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    private static <T> List<T> inParallel(int times, Callable<T> call) throws Exception {
        try (var pool = Executors.newFixedThreadPool(times)) {
            var results = new ArrayList<T>();
            for (var future : pool.invokeAll(Collections.nCopies(times, call))) {
                results.add(future.get());
            }
            return results;
        }
    }
}
