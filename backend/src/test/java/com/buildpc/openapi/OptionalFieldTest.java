package com.buildpc.openapi;

import static org.assertj.core.api.Assertions.assertThat;

import com.buildpc.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class OptionalFieldTest {

    record Reply(String always, String optional) {
    }

    @Autowired JsonMapper json;

    @Test
    void an_empty_optional_field_is_left_out_as_the_typescript_types_say() {
        assertThat(json.writeValueAsString(new Reply("a", null)))
                .as("TypeScript reads optional fields as undefined, not null. FIX: keep "
                        + "spring.jackson.default-property-inclusion: non_null in application.yaml")
                .isEqualTo("{\"always\":\"a\"}");
    }
}
