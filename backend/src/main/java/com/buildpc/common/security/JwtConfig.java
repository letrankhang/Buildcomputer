package com.buildpc.common.security;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.time.Clock;
import java.util.Base64;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Slf4j
@Configuration(proxyBeanMethods = false)
class JwtConfig {

    @Bean
    RSAKey jwtKey(SecurityProperties properties, Environment environment) throws GeneralSecurityException {
        var jwt = properties.jwt();
        RSAPrivateCrtKey privateKey;
        if (!jwt.privateKey().isBlank()) {
            privateKey = parse(jwt.privateKey());
        } else if (environment.acceptsProfiles(Profiles.of("prod"))) {
            throw new IllegalStateException("JWT_PRIVATE_KEY is required in the prod profile");
        } else {
            log.warn("JWT_PRIVATE_KEY is not set: using a temporary key, access tokens end when the API restarts");
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            privateKey = (RSAPrivateCrtKey) generator.generateKeyPair().getPrivate();
        }
        var publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent()));
        return new RSAKey.Builder(publicKey).privateKey(privateKey).keyID(jwt.keyId()).build();
    }

    @Bean
    JwtEncoder jwtEncoder(RSAKey key) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

    @Bean
    JwtDecoder jwtDecoder(RSAKey key, TokenVersions versions, Clock clock) throws JOSEException {
        var decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey())
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        var timestamps = new JwtTimestampValidator();
        timestamps.setClock(clock);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(timestamps, notRevoked(versions)));
        return decoder;
    }

    private static OAuth2TokenValidator<Jwt> notRevoked(TokenVersions versions) {
        var revoked = OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token was revoked", null));
        return token -> {
            var current = versions.current(Long.parseLong(token.getSubject()));
            Long version = token.getClaim(AccessTokenClaims.VERSION);
            return current.isPresent() && version != null && version >= current.getAsInt()
                    ? OAuth2TokenValidatorResult.success()
                    : revoked;
        };
    }

    private static RSAPrivateCrtKey parse(String key) throws GeneralSecurityException {
        var base64 = key.replaceAll("-----[A-Z ]+-----", "").replace("\\n", "").replaceAll("\\s", "");
        return (RSAPrivateCrtKey) KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
    }
}
