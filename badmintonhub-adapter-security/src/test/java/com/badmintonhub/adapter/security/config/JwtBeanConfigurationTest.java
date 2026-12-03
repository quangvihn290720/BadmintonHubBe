package com.badmintonhub.adapter.security.config;

import com.badmintonhub.application.auth.port.out.AccessTokenBlacklist;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtBeanConfigurationTest {

    private static final String SECRET = "badmintonhub-test-secret-change-me-32-bytes";

    private final Set<String> revoked = new HashSet<>();
    private final AccessTokenBlacklist blacklist = new AccessTokenBlacklist() {
        @Override
        public void revoke(final String tokenId, final Duration ttl) {
            revoked.add(tokenId);
        }

        @Override
        public boolean isRevoked(final String tokenId) {
            return revoked.contains(tokenId);
        }
    };

    private final JwtBeanConfiguration configuration = new JwtBeanConfiguration();
    private final JwtEncoder encoder = configuration.jwtEncoder(SECRET);
    private final JwtDecoder decoder = configuration.jwtDecoder(SECRET, blacklist);

    @Test
    void decoderAcceptsTokenThatWasNotLoggedOut() {
        assertEquals("jti-1", decoder.decode(token("jti-1")).getId());
    }

    @Test
    void decoderRejectsLoggedOutToken() {
        final String token = token("jti-1");
        revoked.add("jti-1");

        assertThrows(JwtValidationException.class, () -> decoder.decode(token));
    }

    @Test
    void decoderStillRejectsExpiredToken() {
        final Instant past = Instant.now().minus(Duration.ofHours(2));
        final JwtClaimsSet claims = JwtClaimsSet.builder().subject("user").id("jti-2").issuedAt(past).expiresAt(past.plus(Duration.ofMinutes(15))).build();
        final String expired = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        assertThrows(JwtValidationException.class, () -> decoder.decode(expired));
    }

    private String token(final String jti) {
        final Instant now = Instant.now();
        final JwtClaimsSet claims = JwtClaimsSet.builder().subject("user").id(jti).issuedAt(now).expiresAt(now.plus(Duration.ofMinutes(15))).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
