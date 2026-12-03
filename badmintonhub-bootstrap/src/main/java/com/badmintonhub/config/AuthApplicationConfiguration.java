package com.badmintonhub.config;

import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.LoginAttemptStore;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.application.auth.service.AuthApplicationService;
import com.badmintonhub.application.auth.service.LoginThrottlePolicy;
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

    /** Used only when Redis is disabled; otherwise RedisLoginAttemptStore is the bean. */
    @Bean
    @ConditionalOnMissingBean
    LoginAttemptStore inMemoryLoginAttemptStore() {
        return new InMemoryLoginAttemptStore(Clock.systemUTC());
    }

    @Bean
    LoginUseCase loginUseCase(final NhanVienCredentialRepository nhanvienCredentialRepository, final PasswordVerifier passwordVerifier, final AccessTokenGenerator accessTokenGenerator, final LoginAttemptStore loginAttemptStore, final LoginThrottlePolicy loginThrottlePolicy) {
        return new AuthApplicationService(nhanvienCredentialRepository, passwordVerifier, accessTokenGenerator, loginAttemptStore, loginThrottlePolicy);
    }
}
