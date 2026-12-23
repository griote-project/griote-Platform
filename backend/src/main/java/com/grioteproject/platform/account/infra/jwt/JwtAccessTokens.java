package com.grioteproject.platform.account.infra.jwt;

import com.grioteproject.platform.account.domain.model.Account;
import com.grioteproject.platform.account.domain.port.AccessTokens;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Signs the bearer token with the key {@code JwtConfig} shares with the filter chain. The subject
 * is the account id and {@code role} is what {@code JwtRoleConverter} turns into an authority.
 */
@Component
class JwtAccessTokens implements AccessTokens {

    private final JwtEncoder encoder;
    private final Duration ttl;
    private final Clock clock;

    JwtAccessTokens(JwtEncoder encoder, @Value("${app.jwt.access-ttl:PT1H}") Duration ttl, Clock clock) {
        this.encoder = encoder;
        this.ttl = ttl;
        this.clock = clock;
    }

    @Override
    public String issue(Account account) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(account.getId()))
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .claim("role", account.getRole().name())
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
