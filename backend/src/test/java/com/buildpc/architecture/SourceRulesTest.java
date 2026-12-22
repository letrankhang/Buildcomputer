package com.buildpc.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class SourceRulesTest {

    @Test
    void project_follows_every_rule() throws IOException {
        var violations = new ArrayList<String>();
        try (var paths = Files.walk(Path.of("src"))) {
            for (var path : paths.filter(p -> p.toString().matches(".*\\.(java|sql|yaml)")).toList()) {
                violations.addAll(SourceRules.check(path.toString().replace('\\', '/'), Files.readString(path)));
            }
        }
        assertThat(violations).as("Fix each line as its message says, and nothing else").isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "comment             | A.java                       | int a; // the a",
        "comment             | A.java                       | /** Does it. */",
        "workaround          | A.java                       | // Why: a hack for old browsers.",
        "switched-off        | A.java                       | @SuppressWarnings(\"unchecked\")",
        "role-name           | A.java                       | @PreAuthorize(\"hasRole('ADMIN')\")",
        "public-wildcard     | A.java                       | .requestMatchers(\"/api/v1/auth/**\")",
        "service-impl        | A.java                       | class OrderServiceImpl {}",
        "raw-redis           | A.java                       | private final StringRedisTemplate redis;",
        "system-clock        | A.java                       | var now = Instant.now();",
        "secret-in-tostring  | A.java                       | record Login(String email, String password) {}",
        "secret-in-tostring  | A.java                       | record Reset(@NotNull @OtpCode String code) {}",
        "sql-timestamp       | db/migration/V9__a.sql       | created_at timestamp NOT NULL",
        "sql-money           | db/migration/V9__a.sql       | price double precision",
        "ddl-auto            | application.yaml             | ddl-auto: update",
    })
    void mistake_is_reported_with_its_line_and_a_fix(String id, String file, String code) {
        var path = "src/main/" + file;
        assertThat(SourceRules.check(path, "\n\n" + code + "\n")).singleElement().asString()
                .startsWith(path + ":3 [" + id + "] ").contains("FIX: ");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "// Why: the mail server is slow.",
        "var url = \"http://localhost/*\";",
        "record Login(String password) { public String toString() { return \"\"; } }",
        "record Problem(String code) {}",
        "@PreAuthorize(\"hasAuthority('order:process')\")",
    })
    void good_code_passes(String code) {
        assertThat(SourceRules.check("src/main/A.java", code + "\n")).isEmpty();
    }

    @Test
    void reason_must_fit_on_one_line() {
        assertThat(SourceRules.check("src/main/A.java", "// Why: one\n// Why: two\n")).hasSize(1);
    }
}
