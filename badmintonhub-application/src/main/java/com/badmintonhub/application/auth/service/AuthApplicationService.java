package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

public class AuthApplicationService implements LoginUseCase {

    private final NhanVienCredentialRepository repository;
    private final PasswordVerifier passwordVerifier;
    private final AccessTokenGenerator tokenGenerator;

    public AuthApplicationService(final NhanVienCredentialRepository repository, final PasswordVerifier passwordVerifier, final AccessTokenGenerator tokenGenerator) {
        this.repository = repository;
        this.passwordVerifier = passwordVerifier;
        this.tokenGenerator = tokenGenerator;
    }

    @Override
    public LoginResult login(final LoginCommand command) {
        final NhanVienCredential nhanvien = repository.findByUsername(command.username()).filter(NhanVienCredential::isActive).orElseThrow(this::invalidCredentials);

        if (!passwordVerifier.matches(command.password(), nhanvien.passwordHash())) {
            throw invalidCredentials();
        }

        final AccessToken token = tokenGenerator.generate(nhanvien);
        return new LoginResult(token.value(), "Bearer", token.expiresIn().toSeconds(), nhanvien.id(), nhanvien.username(), nhanvien.role().name());
    }

    private BusinessException invalidCredentials() {
        return new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid credentials");
    }
}

