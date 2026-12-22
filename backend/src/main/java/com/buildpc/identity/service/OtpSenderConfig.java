package com.buildpc.identity.service;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration(proxyBeanMethods = false)
class OtpSenderConfig {

    @Bean
    OtpSender otpSender(JavaMailSender mail, IdentityProperties properties, Environment environment) {
        var settings = properties.mail();
        if (!settings.host().isBlank() && !settings.from().isBlank()) {
            return new MailOtpSender(mail, settings.from());
        }
        if (!settings.host().isBlank() || environment.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException("MAIL_HOST and MAIL_FROM must both be set; prod requires them");
        }
        return new LogOtpSender();
    }
}
