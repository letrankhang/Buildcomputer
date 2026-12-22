package com.buildpc.identity.service;

import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final SessionService sessions;
    private final LoginService logins;
    private final OtpService otp;
    private final AccountMailer sender;

    public void start(String address, String ip) {
        var email = AppUser.normalizeEmail(address);
        otp.countRequest(ip);
        var code = otp.create(OtpPurpose.RESET_PASSWORD, email);
        if (users.existsByEmail(email)) {
            // Why: waiting for the mail server would reveal which addresses have an account.
            Thread.ofVirtual().name("password-reset-mail").start(() -> send(email, code));
        }
    }

    public void finish(String address, String code, String newPassword) {
        var email = AppUser.normalizeEmail(address);
        otp.use(OtpPurpose.RESET_PASSWORD, email, code);
        var user = users.findByEmail(email).orElseThrow(InvalidOtpException::new);
        sessions.changePassword(user.getId(), passwords.encode(newPassword));
        logins.forgetFailures(email);
    }

    private void send(String email, String code) {
        try {
            sender.send(OtpPurpose.RESET_PASSWORD, email, code);
        } catch (MailException e) {
            // Why: the exception message can contain the address.
            log.error("Sending a password reset code failed: {}", e.getClass().getName());
        }
    }
}
