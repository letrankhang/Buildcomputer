package com.buildpc.identity.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;

import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import com.buildpc.common.redis.RedisAccess;
import com.buildpc.common.security.SecretHash;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

// Why: all codes of 6 digits can be hashed in a moment, so Redis holds an HMAC.
@Slf4j
@Service
class OtpService {

    private static final Duration LIFETIME = Duration.ofMinutes(5);
    private static final int MAX_FAILURES = 5;
    private static final Limit RESEND = new Limit(1, Duration.ofSeconds(60));

    private static final RedisScript<Long> STORE = RedisScript.of("""
            redis.call('DEL', KEYS[1])
            redis.call('HSET', KEYS[1], 'mac', ARGV[1], 'failures', 0)
            return redis.call('PEXPIRE', KEYS[1], ARGV[2])
            """, Long.class);

    // Why: one script, so that parallel guesses cannot pass the limit and a code works only once.
    private static final RedisScript<Long> USE = RedisScript.of("""
            local mac = redis.call('HGET', KEYS[1], 'mac')
            if not mac then return 0 end
            if mac == ARGV[1] then
                redis.call('DEL', KEYS[1])
                return 1
            end
            if redis.call('HINCRBY', KEYS[1], 'failures', 1) >= tonumber(ARGV[2]) then
                redis.call('DEL', KEYS[1])
            end
            return 0
            """, Long.class);

    private final RedisAccess redis;
    private final RateLimiter limiter;
    private final Limit perRecipient;
    private final Limit perIp;
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    OtpService(RedisAccess redis, RateLimiter limiter, IdentityProperties properties, Environment environment) {
        var settings = properties.otp();
        this.redis = redis;
        this.limiter = limiter;
        this.perRecipient = new Limit(settings.perRecipientPerHour(), Duration.ofHours(1));
        this.perIp = new Limit(settings.perIpPerHour(), Duration.ofHours(1));
        var secret = settings.hmacSecret().getBytes(StandardCharsets.UTF_8);
        if (secret.length == 0 && !environment.acceptsProfiles(Profiles.of("prod"))) {
            log.warn("OTP_HMAC_SECRET is not set: using a temporary one, pending codes end when the API restarts");
            secret = new byte[32];
            random.nextBytes(secret);
        }
        if (secret.length < 32) {
            throw new IllegalStateException("OTP_HMAC_SECRET must have at least 32 characters");
        }
        this.key = new SecretKeySpec(secret, "HmacSHA256");
    }

    // Why: callers must count first, before anything that tells whether an account exists.
    void countRequest(String ip) {
        limiter.take("otp-ip:" + ip, perIp);
    }

    String create(OtpPurpose purpose, String email) {
        var recipient = SecretHash.sha256(email);
        limiter.take("otp-resend:" + purpose + ":" + recipient, RESEND);
        limiter.take("otp:" + recipient, perRecipient);
        var code = "%06d".formatted(random.nextInt(1_000_000));
        run(STORE, purpose, email, code, Long.toString(LIFETIME.toMillis()));
        return code;
    }

    void use(OtpPurpose purpose, String email, String code) {
        if (run(USE, purpose, email, code, Integer.toString(MAX_FAILURES)) != 1) {
            throw new InvalidOtpException();
        }
    }

    private long run(RedisScript<Long> script, OtpPurpose purpose, String email, String code, String argument) {
        try {
            var redisKey = "otp:" + purpose + ":" + SecretHash.sha256(email);
            return redis.get().execute(script, List.of(redisKey), hmac(purpose, email, code), argument);
        } catch (DataAccessException e) {
            log.error("Codes cannot be sent or checked because Redis failed", e);
            throw new OtpUnavailableException();
        }
    }

    private String hmac(OtpPurpose purpose, String email, String code) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            var text = purpose + ":" + email + ":" + code;
            return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
