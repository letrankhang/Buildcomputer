package com.buildpc.identity.entity;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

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

    @Setter
    private Instant lockedAt;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "user_permission",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "permission_id"))
    private Set<Permission> extraPermissions = new HashSet<>();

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

    public boolean isLocked() {
        return lockedAt != null;
    }

    public void changeRole(Role role) {
        this.role = role;
        if (!role.isStaff()) {
            extraPermissions.clear();
        }
    }

    public void changeExtraPermissions(Set<Permission> permissions) {
        extraPermissions.retainAll(permissions);
        extraPermissions.addAll(permissions);
    }

    public List<String> extraPermissionCodes() {
        return extraPermissions.stream().map(Permission::getCode).sorted().toList();
    }

    public List<String> permissionCodes() {
        return Stream.concat(role.getPermissions().stream(), extraPermissions.stream())
                .map(Permission::getCode)
                .distinct()
                .sorted()
                .toList();
    }

    public static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
