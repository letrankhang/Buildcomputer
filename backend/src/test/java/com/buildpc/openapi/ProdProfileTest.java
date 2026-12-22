package com.buildpc.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.KeyPairGenerator;
import java.util.Base64;

import com.buildpc.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@ActiveProfiles("prod")
class ProdProfileTest {

    @DynamicPropertySource
    static void secrets(DynamicPropertyRegistry registry) throws Exception {
        var key = KeyPairGenerator.getInstance("RSA").generateKeyPair().getPrivate();
        registry.add("security.jwt.private-key", () -> Base64.getEncoder().encodeToString(key.getEncoded()));
        registry.add("identity.otp.hmac-secret", () -> "test-only-secret-with-32-characters");
        registry.add("identity.mail.host", () -> "smtp.example.com");
        registry.add("identity.mail.from", () -> "shop@example.com");
    }

    @Autowired MockMvc mvc;
    @Autowired ApplicationContext context;

    @Test
    void codes_are_mailed_and_never_logged_in_prod() {
        assertThat(context.containsBean("mailOtpSender")).isTrue();
        assertThat(context.containsBean("logOtpSender")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/openapi", "/api/docs", "/api/swagger-ui/index.html"})
    void docs_are_disabled_in_prod(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/v3/api-docs", "/swagger-ui/index.html"})
    void default_docs_paths_are_closed(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }
}
