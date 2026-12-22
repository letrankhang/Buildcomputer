package com.buildpc.identity.service;

import java.time.Clock;

import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.entity.Role;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
class FirstAdminCreator implements ApplicationRunner {

    private final AppUserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final IdentityProperties properties;
    private final Clock clock;

    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByRoleCode(Role.ADMIN)) {
            return;
        }
        var admin = properties.admin();
        if (admin.email().isBlank() || admin.password().isBlank()) {
            log.warn("There is no Admin account. Set ADMIN_EMAIL and ADMIN_PASSWORD, then restart the API");
            return;
        }
        if (admin.password().length() < 10 || admin.password().length() > 128) {
            throw new IllegalStateException("ADMIN_PASSWORD must have 10 to 128 characters");
        }
        var role = roles.findByCode(Role.ADMIN).orElseThrow();
        users.save(new AppUser(admin.email(), passwords.encode(admin.password()), "Admin", role, clock.instant()));
        log.info("Created the first Admin account");
    }
}
