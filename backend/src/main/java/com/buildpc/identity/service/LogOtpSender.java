package com.buildpc.identity.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("!prod")
class LogOtpSender implements OtpSender {

    @Override
    public void send(OtpPurpose purpose, String recipient, String code) {
        log.info("OTP {} for {}: {}", purpose, recipient, code);
    }
}
