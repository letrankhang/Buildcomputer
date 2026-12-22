package com.buildpc.shipping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import com.buildpc.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class ShippingApiTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private long admin;

    @BeforeEach
    void setUp() {
        jdbc.update("delete from shipping_rate");
        admin = jdbc.queryForObject("insert into app_user (email, password_hash, full_name, role_id, created_at) "
                + "select ?, 'x', 'A', id, now() from role where code = 'ADMIN' returning id", Long.class,
                UUID.randomUUID() + "@example.com");
    }

    @Test
    void a_province_without_a_fee_is_not_served() throws Exception {
        assertThat(save("shipping:write", rate("HA_NOI", 30000) + "," + rate("HUE", 0)).getStatus()).isEqualTo(200);
        assertThat(JsonPath.<Integer>read(quote("HA_NOI", 200), "$.fee")).isEqualTo(30000);
        assertThat(JsonPath.<Integer>read(quote("HUE", 200), "$.fee")).isZero();
        assertThat(JsonPath.<String>read(quote("DA_NANG", 409), "$.code")).isEqualTo("SHIPPING_UNAVAILABLE");
        quote("PARIS", 400);
        save("shipping:write", rate("HUE", 0));
        quote("HA_NOI", 409);
    }

    @Test
    void only_changed_fees_are_in_the_audit_log() throws Exception {
        save("shipping:write", rate("HA_NOI", 30000) + "," + rate("HUE", 40000));
        save("shipping:write", rate("HA_NOI", 35000) + "," + rate("HUE", 40000));
        save("shipping:write", rate("HA_NOI", 35000) + "," + rate("HUE", 40000));
        assertThat(jdbc.queryForList("select before_data::text || after_data::text from audit_log "
                + "where action = 'SHIPPING_CHANGED' and actor_id = ? order by id", String.class, admin))
                .hasSize(2).last().asString().contains("30000", "35000").doesNotContain("HUE");
    }

    @Test
    void wrong_tables_and_other_staff_are_refused() throws Exception {
        assertThat(save("shipping:write", rate("HUE", 1) + "," + rate("HUE", 2)).getStatus()).isEqualTo(400);
        assertThat(save("shipping:write", rate("HUE", -1)).getStatus()).isEqualTo(400);
        assertThat(save("order:read", rate("HUE", 1)).getStatus()).isEqualTo(403);
        assertThat(mvc.perform(get("/api/v1/admin/shipping-rates").with(jwt().authorities(List.of())))
                .andReturn().getResponse().getStatus()).isEqualTo(403);
    }

    private static String rate(String province, long fee) {
        return "{\"province\":\"%s\",\"fee\":%d}".formatted(province, fee);
    }

    private MockHttpServletResponse save(String permission, String rates) throws Exception {
        return mvc.perform(put("/api/v1/admin/shipping-rates")
                .with(jwt().jwt(token -> token.subject(Long.toString(admin)))
                        .authorities(new SimpleGrantedAuthority(permission)))
                .contentType(MediaType.APPLICATION_JSON).content("{\"rates\":[" + rates + "]}"))
                .andReturn().getResponse();
    }

    private String quote(String province, int status) throws Exception {
        var response = mvc.perform(get("/api/v1/shipping/quote").param("province", province)).andReturn().getResponse();
        assertThat(response.getStatus()).isEqualTo(status);
        return response.getContentAsString(StandardCharsets.UTF_8);
    }
}
