package com.buildpc.identity.service;

import lombok.extern.slf4j.Slf4j;

@Slf4j
class LogOtpSender implements OtpSender {

    @Override
    public void send(OtpPurpose purpose, String recipient, String code) {
        log.info("OTP {} for {}: {}", purpose, recipient, code);
    }
}
