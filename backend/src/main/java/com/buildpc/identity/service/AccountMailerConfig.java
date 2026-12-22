package com.buildpc.identity.service;

import com.buildpc.common.mail.Mailer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.javamail.JavaMailSender;

@Slf4j
@Configuration(proxyBeanMethods = false)
class AccountMailerConfig {

    @Bean
    AccountMailer accountMailer(JavaMailSender mail, IdentityProperties properties, Environment environment) {
        var settings = properties.mail();
        if (!settings.host().isBlank() && !settings.from().isBlank()) {
            return new SmtpAccountMailer(mail, settings.from(), settings.siteUrl());
        }
        if (!settings.host().isBlank() || environment.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException("MAIL_HOST and MAIL_FROM must both be set; prod requires them");
        }
        return new LogAccountMailer();
    }

    @Bean
    Mailer mailer(JavaMailSender mail, IdentityProperties properties) {
        var settings = properties.mail();
        if (settings.host().isBlank()) {
            return (recipient, subject, text) -> log.info("Mail to {}: {}\n{}", recipient, subject, text);
        }
        return new SmtpMailer(mail, settings.from());
    }
}
