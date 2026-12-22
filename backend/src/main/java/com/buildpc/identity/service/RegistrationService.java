package com.buildpc.identity.service;

import java.time.Clock;

import com.buildpc.identity.dto.RegisterRequest;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.entity.Role;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// Why: no transaction, because hashing and sending mail are slow.
@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final AppUserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final SessionService sessions;
    private final OtpService otp;
    private final AccountMailer sender;
    private final Clock clock;

    public void start(RegisterRequest form, String ip) {
        var email = AppUser.normalizeEmail(form.email());
        otp.countRequest(ip);
        requireFree(email);
        var code = otp.create(OtpPurpose.REGISTER, email);
        try {
            sender.send(OtpPurpose.REGISTER, email, code);
        } catch (MailException e) {
            // Why: the exception message can contain the address.
            log.error("Sending a registration code failed: {}", e.getClass().getName());
            throw new OtpUnavailableException();
        }
    }

    public IssuedSession confirm(RegisterRequest form, String code, String ip) {
        var email = AppUser.normalizeEmail(form.email());
        // Why: checking the address before the code would let anyone test addresses without limit.
        otp.use(OtpPurpose.REGISTER, email, code);
        requireFree(email);
        var user = AppUser.customer(email, passwords.encode(form.password()), form.fullName().strip(),
                roles.findByCode(Role.CUSTOMER).orElseThrow(), clock.instant());
        try {
            return sessions.open(users.saveAndFlush(user), ip);
        } catch (DataIntegrityViolationException e) {
            // Why: someone may finish registering this address after the check.
            requireFree(email);
            throw e;
        }
    }

    private void requireFree(String email) {
        if (users.existsByEmail(email)) {
            throw new EmailTakenException();
        }
    }
}
