package com.buildpc.identity.service;

interface OtpSender {

    void send(OtpPurpose purpose, String recipient, String code);
}
