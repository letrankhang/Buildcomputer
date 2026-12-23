package com.buildpc.shipping.client;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.buildpc.shipping.dto.Parcel;
import com.buildpc.shipping.dto.ParcelStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@ConditionalOnProperty("shipping.fake")
public class FakeCarrier implements Carrier {

    public static final String SIGNATURE = "X-Signature";
    public static final String REFUSED_PHONE = "0900000000";

    private final Map<String, String> parcels = new ConcurrentHashMap<>();
    private final byte[] secret = new byte[32];
    private final JsonMapper json;
    private final Clock clock;

    FakeCarrier(JsonMapper json, Clock clock, Environment environment, @Value("${orders.site-url}") String siteUrl) {
        if (environment.acceptsProfiles(Profiles.of("prod")) || !"localhost".equals(URI.create(siteUrl).getHost())) {
            throw new IllegalStateException("The fake carrier never picks up a parcel. "
                    + "FIX: set SHIPPING_FAKE=false on every site that is not on localhost");
        }
        this.json = json;
        this.clock = clock;
        new SecureRandom().nextBytes(secret);
    }

    @Override
    public String code() {
        return "fake";
    }

    @Override
    public String name() {
        return "Hãng thử nghiệm";
    }

    @Override
    public String create(Parcel parcel) {
        if (REFUSED_PHONE.equals(parcel.phone())) {
            throw new ParcelRejectedException("Số điện thoại người nhận không dùng được");
        }
        return parcels.computeIfAbsent(parcel.key(),
                key -> "THU" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
    }

    @Override
    public Optional<CarrierEvent> read(byte[] body, HttpHeaders headers) {
        var signature = headers.getFirst(SIGNATURE);
        return signature != null && MessageDigest.isEqual(sign(body).getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8))
                ? Optional.of(json.readValue(body, CarrierEvent.class)) : Optional.empty();
    }

    public byte[] report(String trackingCode, ParcelStatus status, String place) {
        return json.writeValueAsBytes(new CarrierEvent(UUID.randomUUID().toString(), trackingCode, status, place,
                clock.instant()));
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
