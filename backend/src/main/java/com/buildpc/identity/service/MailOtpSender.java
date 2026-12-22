package com.buildpc.identity.service;

import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
class MailOtpSender implements OtpSender {

    private final JavaMailSender mail;
    private final IdentityProperties.Mail settings;

    MailOtpSender(JavaMailSender mail, IdentityProperties properties) {
        this.mail = mail;
        this.settings = properties.mail();
        if (settings.host().isBlank() || settings.from().isBlank()) {
            throw new IllegalStateException("MAIL_HOST and MAIL_FROM are required in the prod profile");
        }
    }

    @Override
    public void send(OtpPurpose purpose, String recipient, String code) {
        var action = switch (purpose) {
            case REGISTER -> "đăng ký tài khoản";
            case RESET_PASSWORD -> "đặt lại mật khẩu";
        };
        var message = new SimpleMailMessage();
        message.setFrom(settings.from());
        message.setTo(recipient);
        message.setSubject("Mã xác nhận " + action);
        message.setText("""
                Mã %s của bạn là: %s

                Mã có hiệu lực trong 5 phút. Không đưa mã này cho bất kỳ ai, kể cả nhân viên cửa hàng.
                Nếu bạn không yêu cầu mã, hãy bỏ qua thư này.
                """.formatted(action, code));
        mail.send(message);
    }
}
