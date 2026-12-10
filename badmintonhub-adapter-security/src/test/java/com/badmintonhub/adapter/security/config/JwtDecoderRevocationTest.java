package com.badmintonhub.adapter.security.config;

import com.badmintonhub.adapter.security.session.InMemoryRevokedSessionStore;
import com.badmintonhub.application.shared.DemoVulnerabilities;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Access token của một phiên đã logout phải bị từ chối ngay, không chờ đến lúc hết hạn.
 */
class JwtDecoderRevocationTest {

    private static final String SECRET = "badmintonhub-test-secret-change-me-32-bytes";

    private final JwtBeanConfiguration configuration = new JwtBeanConfiguration();
    private final InMemoryRevokedSessionStore revokedSessions = new InMemoryRevokedSessionStore(Clock.systemUTC());
    private final JwtEncoder encoder = configuration.jwtEncoder(SECRET);
    private final JwtDecoder decoder = configuration.jwtDecoder(SECRET, revokedSessions, DemoVulnerabilities.NONE);

    @Test
    void tokenOfActiveSessionIsAccepted() {
        assertDoesNotThrow(() -> decoder.decode(accessToken(UUID.randomUUID())));
    }

    @Test
    void tokenOfRevokedSessionIsRejectedBeforeItExpires() {
        final UUID sessionId = UUID.randomUUID();
        final String token = accessToken(sessionId);

        revokedSessions.revoke(sessionId, Duration.ofMinutes(15));

        assertThrows(JwtValidationException.class, () -> decoder.decode(token));
    }

    @Test
    void revokingOneSessionDoesNotAffectAnother() {
        revokedSessions.revoke(UUID.randomUUID(), Duration.ofMinutes(15));

        assertDoesNotThrow(() -> decoder.decode(accessToken(UUID.randomUUID())));
    }

    @Test
    void tokenWithoutSidIsStillAccepted() {
        assertDoesNotThrow(() -> decoder.decode(accessToken(null)));
    }

    @Test
    void demoStackWithTokenAfterLogoutStillAcceptsRevokedSession() {
        final JwtDecoder vulnerable = configuration.jwtDecoder(SECRET, revokedSessions,
                new DemoVulnerabilities(false, false, true, false, false, false, false));
        final UUID sessionId = UUID.randomUUID();
        final String token = accessToken(sessionId);

        revokedSessions.revoke(sessionId, Duration.ofMinutes(15));

        assertDoesNotThrow(() -> vulnerable.decode(token));
    }

    @Test
    void malformedSidIsRejected() {
        final JwtClaimsSet.Builder claims = baseClaims().claim("sid", "not-a-uuid");
        final String token = encode(claims.build());

        assertThrows(JwtValidationException.class, () -> decoder.decode(token));
    }

    private String accessToken(final UUID sessionId) {
        final JwtClaimsSet.Builder claims = baseClaims();
        if (sessionId != null) {
            claims.claim("sid", sessionId.toString());
        }
        return encode(claims.build());
    }

    private JwtClaimsSet.Builder baseClaims() {
        final Instant now = Instant.now();
        return JwtClaimsSet.builder()
                .issuer("badmintonhub")
                .subject(UUID.randomUUID().toString())
                .claim("typ", "access")
                .issuedAt(now)
                .notBefore(now)
                .expiresAt(now.plus(Duration.ofMinutes(15)));
    }

    private String encode(final JwtClaimsSet claims) {
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
