package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.port.in.LoginUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.LoginAttemptStore;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.util.Locale;

public class AuthApplicationService implements LoginUseCase {

    private static final String USERNAME_KEY_PREFIX = "username:";
    private static final String IP_KEY_PREFIX = "ip:";

    private final NhanVienCredentialRepository repository;
    private final PasswordVerifier passwordVerifier;
    private final AccessTokenGenerator tokenGenerator;
    private final LoginAttemptStore attemptStore;
    private final LoginThrottlePolicy throttlePolicy;
    private final RefreshTokenManager refreshTokens;

    public AuthApplicationService(final NhanVienCredentialRepository repository, final PasswordVerifier passwordVerifier, final AccessTokenGenerator tokenGenerator, final LoginAttemptStore attemptStore, final LoginThrottlePolicy throttlePolicy, final RefreshTokenManager refreshTokens) {
        this.repository = repository;
        this.passwordVerifier = passwordVerifier;
        this.tokenGenerator = tokenGenerator;
        this.attemptStore = attemptStore;
        this.throttlePolicy = throttlePolicy;
        this.refreshTokens = refreshTokens;
    }

    @Override
    public LoginResult login(final LoginCommand command) {
        final String usernameKey = USERNAME_KEY_PREFIX + normalize(command.username());
        final String ipKey = IP_KEY_PREFIX + command.clientIp();

        // Refuse before touching the password: a locked account stays locked even for the right password,
        // so a brute-force attacker learns nothing from guesses made during the lock.
        rejectIfLocked(usernameKey, throttlePolicy.maxFailuresPerUsername());
        rejectIfLocked(ipKey, throttlePolicy.maxFailuresPerIp());

        final NhanVienCredential nhanvien = repository.findByUsername(command.username())
                .filter(NhanVienCredential::isActive)
                .filter(candidate -> passwordVerifier.matches(command.password(), candidate.passwordHash()))
                .orElseThrow(() -> failedAttempt(usernameKey, ipKey));

        attemptStore.reset(usernameKey);
        final AccessToken token = tokenGenerator.generate(nhanvien);
        final IssuedRefreshToken refreshToken = refreshTokens.issue(nhanvien.id());
        return new LoginResult(token.value(), "Bearer", token.expiresIn().toSeconds(), nhanvien.id(), nhanvien.username(), nhanvien.role().name(), refreshToken.value(), refreshToken.expiresIn().toSeconds());
    }

    private void rejectIfLocked(final String key, final int maxFailures) {
        if (attemptStore.failureCount(key) >= maxFailures) {
            throw new LoginThrottledException(attemptStore.timeUntilReset(key));
        }
    }

    private BusinessException failedAttempt(final String usernameKey, final String ipKey) {
        attemptStore.recordFailure(usernameKey, throttlePolicy.window());
        attemptStore.recordFailure(ipKey, throttlePolicy.window());
        // Same answer for unknown user, inactive user and wrong password, so usernames cannot be enumerated.
        return new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid credentials");
    }

    private static String normalize(final String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }
}

