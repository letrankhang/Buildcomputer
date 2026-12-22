package com.buildpc.identity.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("identity")
record IdentityProperties(@DefaultValue("30") int loginFailuresPerIp, @DefaultValue Admin admin) {

    record Admin(@DefaultValue("") String email, @DefaultValue("") String password) {

        @Override
        public String toString() {
            return "Admin[]";
        }
    }
}
