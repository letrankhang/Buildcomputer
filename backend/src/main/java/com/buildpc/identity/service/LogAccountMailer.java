package com.buildpc.identity.service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
class LogAccountMailer implements AccountMailer {

    @Override
    public void send(OtpPurpose purpose, String recipient, String code) {
        log.info("OTP {} for {}: {}", purpose, recipient, code);
    }

    @Override
    public void sendInvitation(String recipient) {
        log.info("Invitation for {}", recipient);
    }
}
