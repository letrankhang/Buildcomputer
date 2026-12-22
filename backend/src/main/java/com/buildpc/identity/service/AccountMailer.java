package com.buildpc.identity.service;

interface AccountMailer {

    void send(OtpPurpose purpose, String recipient, String code);

    void sendInvitation(String recipient);
}
