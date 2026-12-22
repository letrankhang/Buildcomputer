package com.buildpc.identity.service;

import com.buildpc.common.mail.Mailer;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@RequiredArgsConstructor
class SmtpMailer implements Mailer {

    private final JavaMailSender mail;
    private final String from;

    @Override
    public void send(String recipient, String subject, String text) {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(text);
        mail.send(message);
    }
}
