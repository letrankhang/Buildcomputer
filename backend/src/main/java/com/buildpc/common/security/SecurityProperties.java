package com.buildpc.common.security;

import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** {@code webOrigins}: addresses of the website, exactly as browsers send them in the Origin header. */
@ConfigurationProperties("security")
record SecurityProperties(@DefaultValue Jwt jwt, @DefaultValue Set<String> webOrigins) {

    /** {@code privateKey}: RSA key in PKCS#8, as PEM or as bare base64 on one line. */
    record Jwt(@DefaultValue("") String privateKey, @DefaultValue("default") String keyId) {

        @Override
        public String toString() {
            return "Jwt[keyId=" + keyId + "]";
        }
    }
}
