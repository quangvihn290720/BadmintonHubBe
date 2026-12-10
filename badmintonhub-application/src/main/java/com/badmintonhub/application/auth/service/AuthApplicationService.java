package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.model.TokenSubject;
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
    private final RefreshTokenService refreshTokenService;
    private final LoginAttemptGuard loginAttemptGuard;

    public AuthApplicationService(final NhanVienCredentialRepository repository,
                                  final PasswordVerifier passwordVerifier,
                                  final AccessTokenGenerator tokenGenerator) {
        this(repository, passwordVerifier, tokenGenerator, null, LoginAttemptGuard.disabled());
    }

    public AuthApplicationService(final NhanVienCredentialRepository repository,
                                  final PasswordVerifier passwordVerifier,
                                  final AccessTokenGenerator tokenGenerator,
                                  final RefreshTokenService refreshTokenService,
                                  final LoginAttemptGuard loginAttemptGuard) {
        this.repository = repository;
        this.passwordVerifier = passwordVerifier;
        this.tokenGenerator = tokenGenerator;
        this.refreshTokenService = refreshTokenService;
        this.loginAttemptGuard = loginAttemptGuard;
    }

    @Override
    public LoginResult login(final LoginCommand command) {
        final String guardKey = "staff:" + command.username();
        loginAttemptGuard.ensureNotLocked(guardKey, command.clientIp());

        final NhanVienCredential nhanvien =
                repository.findByUsername(command.username()).filter(NhanVienCredential::isActive).orElse(null);

        if (nhanvien == null || !passwordVerifier.matches(command.password(), nhanvien.passwordHash())) {
            loginAttemptGuard.recordFailure(guardKey, command.clientIp());
            throw invalidCredentials();
        }
        loginAttemptGuard.recordSuccess(guardKey, command.clientIp());

        if (refreshTokenService == null) {
            final AccessToken token = tokenGenerator.generate(nhanvien);
            return new LoginResult(token.value(),
                    "Bearer",
                    token.expiresIn().toSeconds(),
                    nhanvien.id(),
                    nhanvien.username(),
                    nhanvien.role().name());
        }
        final TokenPair pair = refreshTokenService.issue(TokenSubject.staff(nhanvien));
        return new LoginResult(pair.accessToken(),
                pair.tokenType(),
                pair.expiresIn(),
                nhanvien.id(),
                nhanvien.username(),
                nhanvien.role().name(),
                pair.refreshToken(),
                pair.refreshExpiresIn());
    }

    private BusinessException invalidCredentials() {
        return new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid credentials");
    }
}
