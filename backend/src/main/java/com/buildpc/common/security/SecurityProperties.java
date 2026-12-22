package com.buildpc.common.security;

import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("security")
record SecurityProperties(@DefaultValue Jwt jwt, @DefaultValue Set<String> webOrigins) {

    record Jwt(@DefaultValue("") String privateKey, @DefaultValue("default") String keyId) {

        @Override
        public String toString() {
            return "Jwt[keyId=" + keyId + "]";
        }
    }
}
