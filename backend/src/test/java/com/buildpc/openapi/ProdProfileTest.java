package com.buildpc.openapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.buildpc.IntegrationTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@ActiveProfiles("prod")
class ProdProfileTest {

    @Autowired MockMvc mvc;

    @ParameterizedTest
    @ValueSource(strings = {"/api/openapi", "/api/docs", "/api/swagger-ui/index.html", "/v3/api-docs", "/swagger-ui/index.html"})
    void docs_are_disabled_in_prod(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }
}
