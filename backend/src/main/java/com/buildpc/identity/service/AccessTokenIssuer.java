package com.buildpc.identity.service;

import java.time.Clock;
import java.time.Duration;

import com.buildpc.common.security.AccessTokenClaims;
import com.buildpc.identity.entity.AppUser;
import com.buildpc.identity.entity.Permission;
import com.nimbusds.jose.jwk.RSAKey;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AccessTokenIssuer {

    private static final Duration LIFETIME = Duration.ofMinutes(15);

    private final JwtEncoder encoder;
    private final RSAKey key;
    private final Clock clock;

    String issue(AppUser user) {
        var now = clock.instant();
        var role = user.getRole();
        var claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(LIFETIME))
                .claim(AccessTokenClaims.ROLE, role.getCode())
                .claim(AccessTokenClaims.PERMISSIONS,
                        role.getPermissions().stream().map(Permission::getCode).sorted().toList())
                .claim(AccessTokenClaims.VERSION, user.getTokenVersion())
                .build();
        var header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
