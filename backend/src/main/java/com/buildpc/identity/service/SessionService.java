package com.buildpc.identity.service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;

import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.entity.RefreshToken;
import com.buildpc.identity.repository.AppUserRepository;
import com.buildpc.identity.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * A session is a chain of refresh tokens, each usable once.
 * Every change locks the user first: otherwise a refresh in progress could add a token to a session being revoked.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private static final Duration CUSTOMER_LIFETIME = Duration.ofDays(14);
    private static final Duration STAFF_LIFETIME = Duration.ofHours(12);

    private final AppUserRepository users;
    private final RefreshTokenRepository tokens;
    private final AccessTokenIssuer accessTokens;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public IssuedSession open(long userId) {
        var user = users.lockById(userId).orElseThrow(InvalidSessionException::new);
        tokens.deleteExpired(userId, clock.instant());
        return issue(user, UUID.randomUUID());
    }

    /** Commits even when it throws: a reused token must end its session. */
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
