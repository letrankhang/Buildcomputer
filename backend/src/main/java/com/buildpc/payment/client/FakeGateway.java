package com.buildpc.payment.client;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty("payments.fake")
public class FakeGateway implements PaymentGateway {

    public static final String SIGNATURE = "X-Signature";

    public record Attempt(long amount, URI returnTo) {
    }

    private final Map<Long, Attempt> attempts = new ConcurrentHashMap<>();
    private final Map<Long, GatewayResult> results = new ConcurrentHashMap<>();
    private final byte[] secret = new byte[32];
    private final JsonMapper json;
    private final String siteUrl;

    FakeGateway(JsonMapper json, Environment environment, @Value("${orders.site-url}") String siteUrl) {
        if (environment.acceptsProfiles(Profiles.of("prod")) || !"localhost".equals(URI.create(siteUrl).getHost())) {
            throw new IllegalStateException("The fake gateway gives orders away. "
                    + "FIX: set PAYMENT_FAKE=false on every site that is not on localhost");
        }
        this.json = json;
        this.siteUrl = siteUrl;
        new SecureRandom().nextBytes(secret);
    }

    @Override
    public String code() {
        return "fake";
    }

    @Override
    public String name() {
        return "Cổng thử nghiệm";
    }

    @Override
    public URI open(long reference, long amount, String description, URI returnTo) {
        attempts.put(reference, new Attempt(amount, returnTo));
        return URI.create(siteUrl + "/api/v1/fake-gateway/" + reference);
    }

    @Override
    public Optional<GatewayResult> read(byte[] body, HttpHeaders headers) {
        var signature = headers.getFirst(SIGNATURE);
        return signature != null && MessageDigest.isEqual(sign(body).getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8))
                ? Optional.of(json.readValue(body, GatewayResult.class)) : Optional.empty();
    }

    @Override
    public Optional<GatewayResult> ask(long reference) {
        return Optional.ofNullable(results.get(reference));
    }

    public Optional<Attempt> attempt(long reference) {
        return Optional.ofNullable(attempts.get(reference));
    }

    public byte[] finish(long reference, boolean paid) {
        var result = results.computeIfAbsent(reference, key -> new GatewayResult(UUID.randomUUID().toString(), key,
                attempts.get(key).amount(), paid));
        return json.writeValueAsBytes(result);
    }

    public String sign(byte[] body) {
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
