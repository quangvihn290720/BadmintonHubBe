package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.domain.nhanvien.TrangThaiNhanVien;
import com.badmintonhub.domain.nhanvien.VaiTro;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TokenSessionApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-03T10:00:00Z");
    private static final UUID NHANVIEN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final NhanVienCredentialRepository repository = mock(NhanVienCredentialRepository.class);
    private final AccessTokenGenerator tokenGenerator = mock(AccessTokenGenerator.class);
    private final FakeRefreshTokenStore refreshStore = new FakeRefreshTokenStore();
    private final RefreshTokenManager refreshTokens = new RefreshTokenManager(refreshStore, Duration.ofDays(7));
    private final FakeAccessTokenBlacklist blacklist = new FakeAccessTokenBlacklist();
    private final TokenSessionApplicationService service = new TokenSessionApplicationService(
            repository, tokenGenerator, refreshTokens, blacklist, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void refreshIssuesNewAccessAndRefreshTokens() {
        final NhanVienCredential nhanvien = nhanvien(TrangThaiNhanVien.ACTIVE);
        when(repository.findById(NHANVIEN_ID)).thenReturn(Optional.of(nhanvien));
        when(tokenGenerator.generate(nhanvien)).thenReturn(new AccessToken("new-jwt", Duration.ofMinutes(15)));
        final IssuedRefreshToken original = refreshTokens.issue(NHANVIEN_ID);

        final LoginResult result = service.refresh(new RefreshAccessTokenCommand(original.value()));

        assertEquals("new-jwt", result.accessToken());
        assertEquals(900, result.expiresIn());
        assertEquals(NHANVIEN_ID, result.nhanvienId());
        assertEquals("ADMIN", result.role());
        assertNotEquals(original.value(), result.refreshToken());
        assertEquals(Duration.ofDays(7).toSeconds(), result.refreshExpiresIn());
    }

    @Test
    void refreshRejectsLockedNhanVienAndEndsTheSession() {
        when(repository.findById(NHANVIEN_ID)).thenReturn(Optional.of(nhanvien(TrangThaiNhanVien.INACTIVE)));
        final IssuedRefreshToken token = refreshTokens.issue(NHANVIEN_ID);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.refresh(new RefreshAccessTokenCommand(token.value())));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
        assertTrue(refreshStore.currentHashByFamily.isEmpty(), "session must be revoked, not just refused");
    }

    @Test
    void refreshRejectsDeletedNhanVien() {
        when(repository.findById(NHANVIEN_ID)).thenReturn(Optional.empty());
        final IssuedRefreshToken token = refreshTokens.issue(NHANVIEN_ID);

        assertThrows(BusinessException.class, () -> service.refresh(new RefreshAccessTokenCommand(token.value())));
    }

    @Test
    void logoutBlacklistsAccessTokenForItsRemainingLifetime() {
        service.logout(new LogoutCommand("jti-123", NOW.plus(Duration.ofMinutes(10)), null));

        assertEquals(Duration.ofMinutes(10), blacklist.revoked.get("jti-123"));
    }

    @Test
    void logoutRevokesRefreshToken() {
        final IssuedRefreshToken token = refreshTokens.issue(NHANVIEN_ID);

        service.logout(new LogoutCommand("jti-123", NOW.plus(Duration.ofMinutes(10)), token.value()));

        assertThrows(BusinessException.class, () -> service.refresh(new RefreshAccessTokenCommand(token.value())));
    }

    @Test
    void logoutSkipsBlacklistForExpiredAccessToken() {
        service.logout(new LogoutCommand("jti-123", NOW.minusSeconds(1), null));

        assertFalse(blacklist.isRevoked("jti-123"));
    }

    @Test
    void logoutWithoutTokenIdOnlyRevokesRefreshToken() {
        final IssuedRefreshToken token = refreshTokens.issue(NHANVIEN_ID);

        service.logout(new LogoutCommand(null, NOW.plus(Duration.ofMinutes(10)), token.value()));

        assertTrue(blacklist.revoked.isEmpty());
        assertThrows(BusinessException.class, () -> service.refresh(new RefreshAccessTokenCommand(token.value())));
    }

    private static NhanVienCredential nhanvien(final TrangThaiNhanVien status) {
        return new NhanVienCredential(NHANVIEN_ID, "admin", "hash", VaiTro.ADMIN, status);
    }
}
