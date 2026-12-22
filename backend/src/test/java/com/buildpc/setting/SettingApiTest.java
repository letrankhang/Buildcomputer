package com.buildpc.setting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@Transactional
class SettingApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JsonMapper json;

    private long admin;

    @BeforeEach
    void setUp() {
        admin = jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'ADMIN' returning id", Long.class,
                UUID.randomUUID() + "@example.com");
    }

    @Test
    void customers_see_the_contact_details_but_not_the_bank_account() throws Exception {
        assertThat(save("settings:write", form("bankAccount", "0011")).getStatus()).isEqualTo(200);
        var body = mvc.perform(get("/api/v1/shop-info")).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        assertThat(JsonPath.<String>read(body, "$.name")).isEqualTo("Máy tính An");
        assertThat(body).doesNotContain("0011");
        assertThat(jdbc.queryForObject("select after_data ->> 'bankAccount' from audit_log "
                + "where action = 'SETTINGS_CHANGED' order by id desc limit 1", String.class)).isEqualTo("0011");
    }

    @Test
    void an_old_copy_does_not_overwrite_a_newer_one() throws Exception {
        assertThat(save("settings:write", form("name", "Tên khác")).getStatus()).isEqualTo(200);
        assertThat(save("settings:write", form("name", "Tên cũ")).getStatus()).isEqualTo(409);
    }

    @ParameterizedTest
    @CsvSource({"bankOwner,''", "bankAccount,12 34", "email,x", "name,' '", "transferHours,0", "hotline,abc"})
    void wrong_values_are_refused(String field, String value) throws Exception {
        assertThat(save("settings:write", form(field, value)).getStatus()).isEqualTo(400);
    }

    @Test
    void only_the_permission_opens_the_settings() throws Exception {
        assertThat(save("report:view", form("name", "X")).getStatus()).isEqualTo(403);
        assertThat(mvc.perform(get("/api/v1/admin/settings")).andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    private static Map<String, Object> form(String field, Object value) {
        var form = new HashMap<String, Object>(Map.of("name", "Máy tính An", "hotline", "0912 345 678", "email",
                "shop@example.com", "address", "Hà Nội", "bankName", "VCB", "bankAccount", "1", "bankOwner", "AN",
                "transferHours", 24, "version", 0));
        form.put(field, value);
        return form;
    }

    private MockHttpServletResponse save(String permission, Object body) throws Exception {
        return mvc.perform(put("/api/v1/admin/settings").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body))
                        .with(jwt().jwt(token -> token.subject(String.valueOf(admin)))
                                .authorities(new SimpleGrantedAuthority(permission))))
                .andReturn().getResponse();
    }
}
