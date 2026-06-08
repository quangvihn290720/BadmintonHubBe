package com.badmintonhub.config;

import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.application.auth.service.AuthApplicationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AuthApplicationConfiguration {

    @Bean
    LoginUseCase loginUseCase(
            final NhanVienCredentialRepository nhanvienCredentialRepository,
            final PasswordVerifier passwordVerifier,
            final AccessTokenGenerator accessTokenGenerator
    ) {
        return new AuthApplicationService(nhanvienCredentialRepository, passwordVerifier, accessTokenGenerator);
    }
}

