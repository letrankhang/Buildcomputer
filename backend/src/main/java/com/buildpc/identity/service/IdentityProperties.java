package com.buildpc.identity.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("identity")
record IdentityProperties(@DefaultValue("30") int loginFailuresPerIp, @DefaultValue Admin admin,
        @DefaultValue Otp otp, @DefaultValue Mail mail) {

    record Otp(@DefaultValue("") String hmacSecret, @DefaultValue("5") int perRecipientPerHour,
            @DefaultValue("20") int perIpPerHour) {

        @Override
        public String toString() {
            return "Otp[]";
        }
    }

    record Mail(@DefaultValue("") String host, @DefaultValue("") String from,
            @DefaultValue("http://localhost") String siteUrl) {
    }

    record Admin(@DefaultValue("") String email, @DefaultValue("") String password) {

        @Override
        public String toString() {
            return "Admin[]";
        }
    }
}
