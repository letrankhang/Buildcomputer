package com.buildpc.identity.entity;

import java.time.Instant;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "app_user")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String fullName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Role role;

    @Column(nullable = false)
    private int tokenVersion;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant privacyAcceptedAt;

    @Column(length = 15)
    private String phone;

    public AppUser(String email, String passwordHash, String fullName, Role role, Instant now) {
        this.email = normalizeEmail(email);
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.createdAt = now;
    }

    public static AppUser customer(String email, String passwordHash, String fullName, Role role, Instant now) {
        var user = new AppUser(email, passwordHash, fullName, role, now);
        user.privacyAcceptedAt = now;
        return user;
    }

    public void changeProfile(String fullName, String phone) {
        this.fullName = fullName;
        this.phone = phone;
    }

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
