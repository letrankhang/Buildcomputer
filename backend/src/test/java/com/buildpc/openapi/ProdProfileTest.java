package com.buildpc.openapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.security.KeyPairGenerator;
import java.util.Base64;

import com.buildpc.IntegrationTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@ActiveProfiles("prod")
class ProdProfileTest {

    @DynamicPropertySource
    static void jwtKey(DynamicPropertyRegistry registry) throws Exception {
        var key = KeyPairGenerator.getInstance("RSA").generateKeyPair().getPrivate();
        registry.add("security.jwt.private-key", () -> Base64.getEncoder().encodeToString(key.getEncoded()));
    }

    @Autowired MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = {"/api/openapi", "/api/docs", "/api/swagger-ui/index.html"})
    void docs_are_disabled_in_prod(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    // Not open to the public in any profile, so they do not even say whether they exist.
    @ParameterizedTest
    @ValueSource(strings = {"/v3/api-docs", "/swagger-ui/index.html"})
    void default_docs_paths_are_closed(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
    }
}
