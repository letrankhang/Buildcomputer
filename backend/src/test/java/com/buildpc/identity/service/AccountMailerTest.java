package com.buildpc.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.env.MockEnvironment;

class AccountMailerTest {

    private final JavaMailSender mail = mock(JavaMailSender.class);

    @Test
    void mail_carries_the_code_and_its_purpose() {
        new SmtpAccountMailer(mail, "shop@example.com", "https://shop.example")
                .send(OtpPurpose.RESET_PASSWORD, "khach@example.com", "012345");

        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        assertThat(message.getValue().getTo()).containsExactly("khach@example.com");
        assertThat(message.getValue().getFrom()).isEqualTo("shop@example.com");
        assertThat(message.getValue().getSubject()).contains("đặt lại mật khẩu").doesNotContain("012345");
        assertThat(message.getValue().getText()).contains("012345", "5 phút");
    }

    @Test
    void invitation_leads_to_the_page_that_sets_a_password() {
        accountMailer("smtp.example.com", "shop@example.com", new MockEnvironment())
                .sendInvitation("nhan-vien@example.com");

        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        assertThat(message.getValue().getTo()).containsExactly("nhan-vien@example.com");
        assertThat(message.getValue().getText()).contains("https://shop.example/quen-mat-khau");
    }

    @Test
    void prod_needs_a_mail_server_and_a_secret() {
        var prod = new MockEnvironment();
        prod.setActiveProfiles("prod");
        assertThatThrownBy(() -> accountMailer("", "shop@example.com", prod)).hasMessageContaining("MAIL_HOST");
        assertThatThrownBy(() -> new OtpService(null, null, properties("", "", ""), prod))
                .hasMessageContaining("OTP_HMAC_SECRET");
        assertThatThrownBy(() -> new OtpService(null, null, properties("", "", "short"), new MockEnvironment()))
                .hasMessageContaining("OTP_HMAC_SECRET");
    }

    @Test
    void codes_are_mailed_when_a_server_is_set_and_logged_otherwise() {
        var dev = new MockEnvironment();
        assertThat(accountMailer("smtp.example.com", "shop@example.com", dev)).isInstanceOf(SmtpAccountMailer.class);
        assertThat(accountMailer("", "", dev)).isInstanceOf(LogAccountMailer.class);
        assertThatThrownBy(() -> accountMailer("smtp.example.com", "", dev)).hasMessageContaining("MAIL_FROM");
    }

    private AccountMailer accountMailer(String host, String from, MockEnvironment environment) {
        return new AccountMailerConfig().accountMailer(mail, properties(host, from, ""), environment);
    }

    private static IdentityProperties properties(String host, String from, String secret) {
        return new IdentityProperties(30, new IdentityProperties.Admin("", ""),
                new IdentityProperties.Otp(secret, 5, 20), new IdentityProperties.Mail(host, from, "https://shop.example"));
    }
}
