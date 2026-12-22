package com.buildpc.identity.service;

import java.time.Duration;

import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import com.buildpc.common.security.SecretHash;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final Limit PER_ACCOUNT = new Limit(5, WINDOW);

    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final SessionService sessions;
    private final RateLimiter limiter;
    private final Limit perIp;
    private final String unknownUserHash;

    LoginService(AppUserRepository users, PasswordEncoder passwords, SessionService sessions, RateLimiter limiter,
            IdentityProperties properties) {
        this.users = users;
        this.passwords = passwords;
        this.sessions = sessions;
        this.limiter = limiter;
        this.perIp = new Limit(properties.loginFailuresPerIp(), WINDOW);
        this.unknownUserHash = passwords.encode("no such user");
    }

    // Why: no transaction, because checking a password is slow and would hold a database connection.
    public IssuedSession login(String email, String password, String ip) {
        var address = AppUser.normalizeEmail(email);
        var ipKey = "login-ip:" + ip;
        var accountKey = accountKey(address);

        // Why: taken before the check and given back on success, so parallel guesses cannot pass the limit.
        limiter.take(ipKey, perIp);
        limiter.take(accountKey, PER_ACCOUNT);

        var user = users.findByEmail(address);
        // Why: a quick answer for unknown addresses would reveal which ones have an account.
        var matches = passwords.matches(password, user.map(AppUser::getPasswordHash).orElse(unknownUserHash));
        if (user.isEmpty() || !matches) {
            throw new InvalidCredentialsException();
        }
        limiter.giveBack(ipKey, perIp);
        limiter.giveBack(accountKey, PER_ACCOUNT);
        return sessions.open(user.get(), ip);
    }

    void forgetFailures(String email) {
        limiter.clear(accountKey(email));
    }

    private static String accountKey(String email) {
        return "login:" + SecretHash.sha256(email);
    }
}
