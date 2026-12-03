package com.badmintonhub.config;

import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenBlacklist;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.LoginAttemptStore;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.application.auth.port.out.RefreshTokenStore;
import com.badmintonhub.application.auth.service.AuthApplicationService;
import com.badmintonhub.application.auth.service.LoginThrottlePolicy;
import com.badmintonhub.application.auth.service.RefreshTokenManager;
import com.badmintonhub.application.auth.service.TokenSessionApplicationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

@Configuration
class AuthApplicationConfiguration {

    @Bean
    LoginThrottlePolicy loginThrottlePolicy(
            @Value("${badmintonhub.security.login-throttle.max-failures-per-username:5}") final int maxFailuresPerUsername,
            @Value("${badmintonhub.security.login-throttle.max-failures-per-ip:20}") final int maxFailuresPerIp,
            @Value("${badmintonhub.security.login-throttle.window:PT15M}") final Duration window) {
        return new LoginThrottlePolicy(maxFailuresPerUsername, maxFailuresPerIp, window);
    }

    // The in-memory stores below are used only when Redis is disabled; otherwise the Redis adapters are the beans.

    @Bean
    @ConditionalOnMissingBean
    LoginAttemptStore inMemoryLoginAttemptStore() {
        return new InMemoryLoginAttemptStore(Clock.systemUTC());
    }

    @Bean
    @ConditionalOnMissingBean
    RefreshTokenStore inMemoryRefreshTokenStore() {
        return new InMemoryRefreshTokenStore(Clock.systemUTC());
    }

    @Bean
    @ConditionalOnMissingBean
    AccessTokenBlacklist inMemoryAccessTokenBlacklist() {
        return new InMemoryAccessTokenBlacklist(Clock.systemUTC());
    }

    @Bean
    RefreshTokenManager refreshTokenManager(final RefreshTokenStore refreshTokenStore,
                                            @Value("${badmintonhub.security.refresh-token.expires-in:P7D}") final Duration expiresIn) {
        return new RefreshTokenManager(refreshTokenStore, expiresIn);
    }

    @Bean
    LoginUseCase loginUseCase(final NhanVienCredentialRepository nhanvienCredentialRepository, final PasswordVerifier passwordVerifier, final AccessTokenGenerator accessTokenGenerator, final LoginAttemptStore loginAttemptStore, final LoginThrottlePolicy loginThrottlePolicy, final RefreshTokenManager refreshTokenManager) {
        return new AuthApplicationService(nhanvienCredentialRepository, passwordVerifier, accessTokenGenerator, loginAttemptStore, loginThrottlePolicy, refreshTokenManager);
    }

    /** Implements both RefreshAccessTokenUseCase and LogoutUseCase. */
    @Bean
    TokenSessionApplicationService tokenSessionApplicationService(final NhanVienCredentialRepository nhanvienCredentialRepository, final AccessTokenGenerator accessTokenGenerator, final RefreshTokenManager refreshTokenManager, final AccessTokenBlacklist accessTokenBlacklist) {
        return new TokenSessionApplicationService(nhanvienCredentialRepository, accessTokenGenerator, refreshTokenManager, accessTokenBlacklist, Clock.systemUTC());
    }
}
