package com.buildpc.identity.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@RequiredArgsConstructor
class SmtpAccountMailer implements AccountMailer {

    private final JavaMailSender mail;
    private final String from;
    private final String siteUrl;

    @Override
    public void send(OtpPurpose purpose, String recipient, String code) {
        var action = switch (purpose) {
            case REGISTER -> "đăng ký tài khoản";
            case RESET_PASSWORD -> "đặt lại mật khẩu";
        };
        deliver(recipient, "Mã xác nhận " + action, """
                Mã %s của bạn là: %s

                Mã có hiệu lực trong 5 phút. Không đưa mã này cho bất kỳ ai, kể cả nhân viên cửa hàng.
                Nếu bạn không yêu cầu mã, hãy bỏ qua thư này.
                """.formatted(action, code));
    }

    @Override
    public void sendInvitation(String recipient) {
        deliver(recipient, "Tài khoản nhân viên Buildcomputer", """
                Cửa hàng đã tạo tài khoản nhân viên cho địa chỉ email này.

                Để đặt mật khẩu và bắt đầu dùng, hãy mở trang sau rồi nhập email của bạn:
                %s/quen-mat-khau
                """.formatted(siteUrl));
    }

    private void deliver(String recipient, String subject, String text) {
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(text);
        mail.send(message);
    }
}
