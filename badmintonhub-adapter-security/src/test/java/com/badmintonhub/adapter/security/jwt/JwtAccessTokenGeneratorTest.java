package com.badmintonhub.adapter.security.jwt;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.service.AccessToken;
import com.badmintonhub.domain.nhanvien.TrangThaiNhanVien;
import com.badmintonhub.domain.nhanvien.VaiTro;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;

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
}


