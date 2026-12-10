package com.badmintonhub.adapter.security.config;

import com.badmintonhub.application.auth.port.out.RevokedSessionStore;
import com.badmintonhub.application.shared.DemoVulnerabilities;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.UUID;


@Configuration
class JwtBeanConfiguration {

    private static final int MIN_SECRET_BYTES = 32;
    private static final String ISSUER = "badmintonhub";
    private static final String SESSION_ID_CLAIM = "sid";

    @Bean
    PasswordEncoder passwordEncoder(@Value("${badmintonhub.security.bcrypt-strength:12}") final int strength) {
        return new BCryptPasswordEncoder(strength);
    }

    @Bean
    JwtEncoder jwtEncoder(@Value("${badmintonhub.security.jwt.secret}") final String secret) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(secretKey(secret)));
    }

    @Bean
    JwtDecoder jwtDecoder(@Value("${badmintonhub.security.jwt.secret}") final String secret,
                          final RevokedSessionStore revokedSessions,
                          final DemoVulnerabilities demoVulnerabilities) {
        final NimbusJwtDecoder decoder =
                NimbusJwtDecoder.withSecretKey(secretKey(secret)).macAlgorithm(MacAlgorithm.HS256).build();
        final OAuth2TokenValidator<Jwt> accessTokenType = jwt -> "access".equals(jwt.getClaimAsString("typ"))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Not an access token", null));
        // Stack demo lỗ hổng: bỏ kiểm tra phiên đã đăng xuất, access token còn dùng được tới khi hết hạn.
        final OAuth2TokenValidator<Jwt> session = demoVulnerabilities.tokenAfterLogout()
                ? jwt -> OAuth2TokenValidatorResult.success()
                : sessionNotRevoked(revokedSessions);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(ISSUER),
                accessTokenType,
                session));
        return decoder;
    }

    /**
     * Từ chối access token thuộc phiên đã logout (hoặc bị thu hồi vì refresh token bị dùng lại). Token không có
     * {@code sid} (cấp trước khi có tính năng này) vẫn được chấp nhận đến khi hết hạn.
     */
    private static OAuth2TokenValidator<Jwt> sessionNotRevoked(final RevokedSessionStore revokedSessions) {
        return jwt -> {
            final String sid = jwt.getClaimAsString(SESSION_ID_CLAIM);
            if (sid == null) {
                return OAuth2TokenValidatorResult.success();
            }
            final UUID sessionId;
            try {
                sessionId = UUID.fromString(sid);
            } catch (final IllegalArgumentException ex) {
                return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Malformed session id", null));
            }
            return revokedSessions.isRevoked(sessionId)
                    ? OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Session has been logged out", null))
                    : OAuth2TokenValidatorResult.success();
        };
    }

    private SecretKey secretKey(final String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT secret must be at least " + MIN_SECRET_BYTES + " bytes");
        }
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
