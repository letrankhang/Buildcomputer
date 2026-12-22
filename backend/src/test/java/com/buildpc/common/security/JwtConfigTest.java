package com.buildpc.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class JwtConfigTest {

    private final JwtConfig config = new JwtConfig();

    @Test
    void prod_does_not_start_without_a_key() {
        var prod = new MockEnvironment();
        prod.setActiveProfiles("prod");
        assertThatThrownBy(() -> config.jwtKey(properties(""), prod)).hasMessageContaining("JWT_PRIVATE_KEY");
    }

    @Test
    void reads_the_same_key_as_pem_or_as_one_line() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var pair = generator.generateKeyPair();
        var line = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());
        var pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder().encodeToString(pair.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";

        for (var text : new String[] {line, pem, pem.replace("\n", "\\n")}) {
            var key = config.jwtKey(properties(text), new MockEnvironment());
            assertThat(key.toRSAPublicKey()).isEqualTo(pair.getPublic());
            assertThat(key.getKeyID()).isEqualTo("k1");
        }
    }

    private static SecurityProperties properties(String key) {
        return new SecurityProperties(new SecurityProperties.Jwt(key, "k1"), Set.of());
    }
}
