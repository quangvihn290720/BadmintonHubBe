package com.badmintonhub.adapter.security.jwt;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.service.AccessToken;
import com.badmintonhub.domain.nhanvien.TrangThaiNhanVien;
import com.badmintonhub.domain.nhanvien.VaiTro;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JwtAccessTokenGeneratorTest {

    private static final SecretKey KEY = new SecretKeySpec(
            "badmintonhub-test-secret-change-me-32-bytes".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

    private final JwtAccessTokenGenerator generator = new JwtAccessTokenGenerator(
            new NimbusJwtEncoder(new ImmutableSecret<>(KEY)), Duration.ofHours(1));

    @Test
    void generateReturnsSignedToken() {
        final AccessToken token = generator.generate(nhanvien());

        assertFalse(token.value().isBlank());
    }

    @Test
    void everyTokenCarriesItsOwnIdSoItCanBeRevoked() {
        final NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(KEY).macAlgorithm(MacAlgorithm.HS256).build();

        final Jwt first = decoder.decode(generator.generate(nhanvien()).value());
        final Jwt second = decoder.decode(generator.generate(nhanvien()).value());

        assertNotNull(first.getId());
        assertNotEquals(first.getId(), second.getId());
    }

    private static NhanVienCredential nhanvien() {
        return new NhanVienCredential(UUID.randomUUID(), "admin", "hash", VaiTro.ADMIN, TrangThaiNhanVien.ACTIVE);
    }
}
