package com.badmintonhub.adapter.security.jwt;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.service.AccessToken;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

@Component
class JwtAccessTokenGenerator implements AccessTokenGenerator {

    private final JwtEncoder jwtEncoder;
    private final Duration expiresIn;

    JwtAccessTokenGenerator(final JwtEncoder jwtEncoder, @Value("${badmintonhub.security.jwt.expires-in:PT1H}") final Duration expiresIn) {
        this.jwtEncoder = jwtEncoder;
        this.expiresIn = expiresIn;
    }

    @Override
    public AccessToken generate(final NhanVienCredential nhanvien) {
        final Instant now = Instant.now();
        final JwtClaimsSet claims = JwtClaimsSet.builder().id(UUID.randomUUID().toString()).subject(nhanvien.id().toString()).claim("username", nhanvien.username()).claim("role", nhanvien.role().name()).issuedAt(now).expiresAt(now.plus(expiresIn)).build();
        final JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        return new AccessToken(jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), expiresIn);
    }
}

