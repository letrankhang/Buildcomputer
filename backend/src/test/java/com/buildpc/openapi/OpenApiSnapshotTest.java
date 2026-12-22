package com.buildpc.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import com.buildpc.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/** The frontend generates its types from openapi.json, so the file must always match the code. */
@IntegrationTest
class OpenApiSnapshotTest {

    private static final Path SNAPSHOT = Path.of("openapi.json");
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
            .build();

    @Autowired MockMvc mvc;

    @Test
    void committed_openapi_matches_code() throws Exception {
        var raw = mvc.perform(get("/api/openapi")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        Map<?, ?> document = JSON.readValue(raw, Map.class);
        document.remove("servers"); // Depends on where the test runs.
        var actual = JSON.writeValueAsString(document).replace("\r\n", "\n") + "\n";

        if (Boolean.getBoolean("openapi.update")) {
            Files.writeString(SNAPSHOT, actual);
        }

        assertThat(SNAPSHOT).as("Run: ./mvnw test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true").exists();
        assertThat(Files.readString(SNAPSHOT).replace("\r\n", "\n"))
                .as("API changed. Run: ./mvnw test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true, "
                        + "then npm run api:types in frontend/")
                .isEqualTo(actual)
                .contains("\"ProblemResponse\"", "\"FieldErrorItem\" : {", "\"/api/v1/status\"");
    }

    @Test
    void swagger_ui_is_served_in_dev() throws Exception {
        var target = mvc.perform(get("/api/docs")).andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(target).startsWith("/api/");
        mvc.perform(get(target)).andExpect(status().isOk());
    }
}
