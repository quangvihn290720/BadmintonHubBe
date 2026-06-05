package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.EmployeeCredential;
import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.EmployeeCredentialRepository;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

public class AuthApplicationService implements LoginUseCase {

    private final EmployeeCredentialRepository repository;
    private final PasswordVerifier passwordVerifier;
    private final AccessTokenGenerator tokenGenerator;

    public AuthApplicationService(final EmployeeCredentialRepository repository, final PasswordVerifier passwordVerifier, final AccessTokenGenerator tokenGenerator) {
        this.repository = repository;
        this.passwordVerifier = passwordVerifier;
        this.tokenGenerator = tokenGenerator;
    }

    @Override
    public LoginResult login(final LoginCommand command) {
        final EmployeeCredential employee = repository.findByUsername(command.username()).filter(EmployeeCredential::isActive).orElseThrow(this::invalidCredentials);

        if (!passwordVerifier.matches(command.password(), employee.passwordHash())) {
            throw invalidCredentials();
        }

        final AccessToken token = tokenGenerator.generate(employee);
        return new LoginResult(token.value(), "Bearer", token.expiresIn().toSeconds(), employee.id(), employee.username(), employee.role().name());
    }

    private BusinessException invalidCredentials() {
        return new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid credentials");
    }
}
