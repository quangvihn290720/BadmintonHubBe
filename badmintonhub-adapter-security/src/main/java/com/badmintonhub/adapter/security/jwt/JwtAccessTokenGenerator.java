package com.badmintonhub.adapter.security.jwt;

import com.badmintonhub.application.auth.model.TokenSubject;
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

    static final String ISSUER = "badmintonhub";
    static final String SESSION_ID_CLAIM = "sid";

    private final JwtEncoder jwtEncoder;
    private final Duration expiresIn;

    JwtAccessTokenGenerator(final JwtEncoder jwtEncoder,
                            @Value("${badmintonhub.security.jwt.expires-in:PT15M}") final Duration expiresIn) {
        this.jwtEncoder = jwtEncoder;
        this.expiresIn = expiresIn;
    }

    @Override
    public AccessToken generate(final TokenSubject subject, final UUID sessionId) {
        final Instant now = Instant.now();
        final JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .id(UUID.randomUUID().toString())
                .subject(subject.id().toString())
                .claim("username", subject.username())
                .claim("role", subject.role())
                .claim("sub_type", subject.type().name())
                .claim("typ", "access")
                .issuedAt(now)
                .notBefore(now)
                .expiresAt(now.plus(expiresIn));
        if (sessionId != null) {
            claims.claim(SESSION_ID_CLAIM, sessionId.toString());
        }
        final JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        return new AccessToken(jwtEncoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue(),
                expiresIn);
    }
}
