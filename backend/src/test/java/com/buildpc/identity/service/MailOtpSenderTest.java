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

class MailOtpSenderTest {

    private final JavaMailSender mail = mock(JavaMailSender.class);

    @Test
    void mail_carries_the_code_and_its_purpose() {
        new MailOtpSender(mail, properties("smtp.example.com", "shop@example.com", ""))
                .send(OtpPurpose.RESET_PASSWORD, "khach@example.com", "012345");

        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        assertThat(message.getValue().getTo()).containsExactly("khach@example.com");
        assertThat(message.getValue().getFrom()).isEqualTo("shop@example.com");
        assertThat(message.getValue().getSubject()).contains("đặt lại mật khẩu").doesNotContain("012345");
        assertThat(message.getValue().getText()).contains("012345", "5 phút");
    }

    @Test
    void prod_needs_a_mail_server_and_a_secret() {
        assertThatThrownBy(() -> new MailOtpSender(mail, properties("", "shop@example.com", "")))
                .hasMessageContaining("MAIL_HOST");
        var prod = new MockEnvironment();
        prod.setActiveProfiles("prod");
        assertThatThrownBy(() -> new OtpService(null, null, properties("", "", ""), prod))
                .hasMessageContaining("OTP_HMAC_SECRET");
        assertThatThrownBy(() -> new OtpService(null, null, properties("", "", "short"), new MockEnvironment()))
                .hasMessageContaining("OTP_HMAC_SECRET");
    }

    private static IdentityProperties properties(String host, String from, String secret) {
        return new IdentityProperties(30, new IdentityProperties.Admin("", ""),
                new IdentityProperties.Otp(secret, 5, 20), new IdentityProperties.Mail(host, from));
    }
}
