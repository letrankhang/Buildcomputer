package com.buildpc.identity.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.security.Actor;
import com.buildpc.common.security.SecretHash;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.entity.RefreshToken;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Why: every change locks the user first, or a refresh in progress could revive a revoked session.
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private static final Duration CUSTOMER_LIFETIME = Duration.ofDays(14);
    private static final Duration STAFF_LIFETIME = Duration.ofHours(12);

    private final AppUserRepository users;
    private final RefreshTokenRepository tokens;
    private final AccessTokenIssuer accessTokens;
    private final TokenVersionService tokenVersions;
    private final AuditService audit;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public IssuedSession open(AppUser verified, String ip) {
        var user = users.lockById(verified.getId()).orElseThrow(InvalidCredentialsException::new);
        if (!user.getPasswordHash().equals(verified.getPasswordHash())) {
            // Why: the password was reset in the meantime, so the old one must not open a session.
            throw new InvalidCredentialsException();
        }
        if (user.isLocked()) {
            throw new AccountLockedException();
        }
        if (user.getRole().isStaff()) {
            audit.record(new Actor(user.getId(), ip), "STAFF_LOGIN",
                    new AuditTarget("ACCOUNT", user.getId(), user.getEmail()), null, null);
        }
        tokens.deleteExpired(user.getId(), clock.instant());
        return issue(user, UUID.randomUUID());
    }

    // Why: a reused token must end its session even though this throws.
    @Transactional(noRollbackFor = InvalidSessionException.class)
    public IssuedSession refresh(String refreshToken) {
        var token = tokens.findByTokenHash(SecretHash.sha256(refreshToken)).orElseThrow(InvalidSessionException::new);
        var user = users.lockById(token.getUserId()).orElseThrow(InvalidSessionException::new);
        var now = clock.instant();
        if (tokens.markUsed(token.getId(), now) == 0) {
            if (tokens.revokeSession(token.getSessionId(), now) > 0) {
                log.warn("Refresh token reused, session revoked for user {}", user.getId());
            }
            throw new InvalidSessionException();
        }
        if (!now.isBefore(token.getExpiresAt())) {
            throw new InvalidSessionException();
        }
        return issue(user, token.getSessionId());
    }

    @Transactional
    public void close(String refreshToken) {
        tokens.findByTokenHash(SecretHash.sha256(refreshToken)).ifPresent(token -> {
            users.lockById(token.getUserId());
            tokens.revokeSession(token.getSessionId(), clock.instant());
        });
    }

    @Transactional
    public void changePassword(long userId, String passwordHash) {
        users.lockById(userId);
        users.changePassword(userId, passwordHash);
        endAll(userId);
    }

    @Transactional
    public void endAll(long userId) {
        users.lockById(userId);
        tokens.revokeAll(userId, clock.instant());
        tokenVersions.revokeAccessTokens(userId);
    }

    private IssuedSession issue(AppUser user, UUID sessionId) {
        var bytes = new byte[32];
        random.nextBytes(bytes);
        var refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var lifetime = user.getRole().isStaff() ? STAFF_LIFETIME : CUSTOMER_LIFETIME;
        var now = clock.instant();
        tokens.save(new RefreshToken(user.getId(), sessionId, SecretHash.sha256(refreshToken), now,
                now.plus(lifetime)));
        return new IssuedSession(accessTokens.issue(user), refreshToken, lifetime);
    }
}
