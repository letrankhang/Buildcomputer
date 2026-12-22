package com.buildpc.common.mail;

public interface Mailer {

    void send(String recipient, String subject, String text);
}
