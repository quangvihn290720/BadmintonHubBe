package com.badmintonhub.adapter.security.jwt;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.model.TokenSubject;
import com.badmintonhub.application.auth.service.AccessToken;
import com.badmintonhub.domain.nhanvien.TrangThaiNhanVien;
import com.badmintonhub.domain.nhanvien.VaiTro;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class JwtAccessTokenGeneratorTest {

    @Test
    void generateReturnsSignedToken() {
        final byte[] secret = "badmintonhub-test-secret-change-me-32-bytes".getBytes(StandardCharsets.UTF_8);
        final JwtAccessTokenGenerator generator = new JwtAccessTokenGenerator(
                new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(secret, "HmacSHA256"))),
                Duration.ofHours(1)
        );

        final AccessToken token = generator.generate(new NhanVienCredential(
                UUID.randomUUID(),
                "admin",
                "hash",
                VaiTro.ADMIN,
                TrangThaiNhanVien.ACTIVE
        ));

        assertFalse(token.value().isBlank());
    }

    @Test
    void sessionIdIsWrittenAsSidClaim() {
        final byte[] secret = "badmintonhub-test-secret-change-me-32-bytes".getBytes(StandardCharsets.UTF_8);
        final SecretKeySpec key = new SecretKeySpec(secret, "HmacSHA256");
        final JwtAccessTokenGenerator generator = new JwtAccessTokenGenerator(
                new NimbusJwtEncoder(new ImmutableSecret<>(key)), Duration.ofMinutes(15));
        final UUID sessionId = UUID.randomUUID();

        final AccessToken token = generator.generate(TokenSubject.customer(UUID.randomUUID(), "a@example.com"),
                sessionId);

        final Jwt jwt = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build()
                .decode(token.value());
        assertEquals(sessionId.toString(), jwt.getClaimAsString("sid"));
    }

    @Test
    void tokenWithoutSessionHasNoSidClaim() {
        final byte[] secret = "badmintonhub-test-secret-change-me-32-bytes".getBytes(StandardCharsets.UTF_8);
        final SecretKeySpec key = new SecretKeySpec(secret, "HmacSHA256");
        final JwtAccessTokenGenerator generator = new JwtAccessTokenGenerator(
                new NimbusJwtEncoder(new ImmutableSecret<>(key)), Duration.ofMinutes(15));

        final AccessToken token = generator.generate(TokenSubject.customer(UUID.randomUUID(), "a@example.com"));

        final Jwt jwt = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build()
                .decode(token.value());
        assertNull(jwt.getClaimAsString("sid"));
    }
}


