package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.port.in.LogoutUseCase;
import com.badmintonhub.application.auth.port.in.RefreshAccessTokenUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenBlacklist;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.time.Clock;
import java.time.Duration;

/**
 * Keeps a logged-in session going (refresh) and ends it (logout).
 */
public class TokenSessionApplicationService implements RefreshAccessTokenUseCase, LogoutUseCase {

    private final NhanVienCredentialRepository repository;
    private final AccessTokenGenerator tokenGenerator;
    private final RefreshTokenManager refreshTokens;
    private final AccessTokenBlacklist blacklist;
    private final Clock clock;

    public TokenSessionApplicationService(final NhanVienCredentialRepository repository, final AccessTokenGenerator tokenGenerator, final RefreshTokenManager refreshTokens, final AccessTokenBlacklist blacklist, final Clock clock) {
        this.repository = repository;
        this.tokenGenerator = tokenGenerator;
        this.refreshTokens = refreshTokens;
        this.blacklist = blacklist;
        this.clock = clock;
    }

    @Override
    public LoginResult refresh(final RefreshAccessTokenCommand command) {
        final RotatedRefreshToken rotated = refreshTokens.rotate(command.refreshToken());
        final NhanVienCredential nhanvien = repository.findById(rotated.nhanvienId())
                .filter(NhanVienCredential::isActive)
                .orElseThrow(() -> {
                    // Locked or deleted since login: end the session for good instead of refusing once.
                    refreshTokens.revoke(rotated.next().value());
                    return new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid refresh token");
                });

        final AccessToken accessToken = tokenGenerator.generate(nhanvien);
        return new LoginResult(accessToken.value(), "Bearer", accessToken.expiresIn().toSeconds(), nhanvien.id(),
                nhanvien.username(), nhanvien.role().name(), rotated.next().value(), rotated.next().expiresIn().toSeconds());
    }

    @Override
    public void logout(final LogoutCommand command) {
        if (command.accessTokenId() != null && command.accessTokenExpiresAt() != null) {
            final Duration remaining = Duration.between(clock.instant(), command.accessTokenExpiresAt());
            if (remaining.isPositive()) {
                blacklist.revoke(command.accessTokenId(), remaining);
            }
        }
        if (command.refreshToken() != null && !command.refreshToken().isBlank()) {
            refreshTokens.revoke(command.refreshToken());
        }
    }
}
