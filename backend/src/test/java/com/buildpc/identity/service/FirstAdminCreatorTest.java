package com.buildpc.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;

import com.buildpc.IntegrationTest;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.RefreshTokenRepository;
import com.buildpc.identity.repository.RoleRepository;
import com.buildpc.identity.repository.UserAddressRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class FirstAdminCreatorTest {

    @Autowired AppUserRepository users;
    @Autowired RefreshTokenRepository tokens;
    @Autowired UserAddressRepository addresses;
    @Autowired RoleRepository roles;
    @Autowired PasswordEncoder passwords;

    @BeforeEach
    void noUsers() {
        tokens.deleteAllInBatch();
        addresses.deleteAllInBatch();
        users.deleteAllInBatch();
    }

    @Test
    void creates_one_admin_and_never_touches_it_again(CapturedOutput output) {
        start("Chu@Example.com", "mat-khau-dau-tien");
        start("khac@example.com", "mat-khau-thu-hai");

        assertThat(users.findAll()).singleElement().satisfies(admin -> {
            assertThat(admin.getEmail()).isEqualTo("chu@example.com");
            assertThat(admin.getRole().getCode()).isEqualTo("ADMIN");
            assertThat(passwords.matches("mat-khau-dau-tien", admin.getPasswordHash())).isTrue();
        });
        assertThat(output).doesNotContain("mat-khau-dau-tien");
    }

    @Test
    void warns_when_no_admin_is_configured(CapturedOutput output) {
        start("", "");
        assertThat(users.count()).isZero();
        assertThat(output).contains("ADMIN_EMAIL");
    }

    @Test
    void refuses_a_short_password() {
        assertThatThrownBy(() -> start("chu@example.com", "ngan")).hasMessageContaining("10 to 128");
    }

    private void start(String email, String password) {
        var properties = new IdentityProperties(30, new IdentityProperties.Admin(email, password),
                new IdentityProperties.Otp("", 5, 20), new IdentityProperties.Mail("", "", ""));
        new FirstAdminCreator(users, roles, passwords, properties, Clock.systemUTC()).run(null);
    }
}
