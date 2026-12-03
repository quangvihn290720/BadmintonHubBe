package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.NhanVienCredential;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.NhanVienCredentialRepository;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.domain.nhanvien.TrangThaiNhanVien;
import com.badmintonhub.domain.nhanvien.VaiTro;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthApplicationServiceTest {

    private static final String IP = "203.0.113.10";
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final LoginThrottlePolicy POLICY = new LoginThrottlePolicy(5, 20, WINDOW);

    private final NhanVienCredentialRepository repository = mock(NhanVienCredentialRepository.class);
    private final PasswordVerifier passwordVerifier = mock(PasswordVerifier.class);
    private final AccessTokenGenerator tokenGenerator = mock(AccessTokenGenerator.class);
    private final FakeLoginAttemptStore attemptStore = new FakeLoginAttemptStore();
    private final FakeRefreshTokenStore refreshStore = new FakeRefreshTokenStore();
    private final RefreshTokenManager refreshTokens = new RefreshTokenManager(refreshStore, Duration.ofDays(7));
    private final AuthApplicationService service = new AuthApplicationService(repository, passwordVerifier, tokenGenerator, attemptStore, POLICY, refreshTokens);

    @Test
    void loginReturnsTokenForValidActiveNhanVien() {
        final NhanVienCredential nhanvien = givenAdminWithPassword("admin123");

        final LoginResult result = service.login(new LoginCommand("admin", "admin123", IP));

        assertEquals("jwt", result.accessToken());
        assertEquals("Bearer", result.tokenType());
        assertEquals(3600, result.expiresIn());
        assertEquals(nhanvien.id(), result.nhanvienId());
        assertEquals("admin", result.username());
        assertEquals("ADMIN", result.role());
    }

    @Test
    void loginIssuesRefreshTokenThatCanBeRotated() {
        final NhanVienCredential nhanvien = givenAdminWithPassword("admin123");

        final LoginResult result = service.login(new LoginCommand("admin", "admin123", IP));

        assertEquals(Duration.ofDays(7).toSeconds(), result.refreshExpiresIn());
        assertEquals(nhanvien.id(), refreshTokens.rotate(result.refreshToken()).nhanvienId());
    }

    @Test
    void loginRejectsInvalidCredentials() {
        givenAdminWithPassword("admin123");

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.login(new LoginCommand("admin", "wrong", IP)));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    @Test
    void loginRejectsInactiveNhanVien() {
        final NhanVienCredential inactive = new NhanVienCredential(UUID.randomUUID(), "admin", "hash", VaiTro.ADMIN, TrangThaiNhanVien.INACTIVE);
        when(repository.findByUsername("admin")).thenReturn(Optional.of(inactive));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.login(new LoginCommand("admin", "admin123", IP)));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    @Test
    void lockedUsernameIsRejectedEvenWithCorrectPassword() {
        givenAdminWithPassword("admin123");
        failLogins("admin", 5, IP);

        final LoginThrottledException exception = assertThrows(LoginThrottledException.class,
                () -> service.login(new LoginCommand("admin", "admin123", IP)));

        assertEquals(ErrorCode.TOO_MANY_REQUESTS, exception.getErrorCode());
        assertEquals(WINDOW, exception.retryAfter());
    }

    @Test
    void usernameIsNotLockedBeforeReachingLimit() {
        givenAdminWithPassword("admin123");
        failLogins("admin", 4, IP);

        final LoginResult result = service.login(new LoginCommand("admin", "admin123", IP));

        assertEquals("jwt", result.accessToken());
    }

    @Test
    void usernameLockIgnoresLetterCaseAndSurroundingSpaces() {
        givenAdminWithPassword("admin123");
        failLogins("ADMIN", 3, IP);
        failLogins(" Admin ", 2, IP);

        assertThrows(LoginThrottledException.class,
                () -> service.login(new LoginCommand("admin", "admin123", IP)));
    }

    @Test
    void usernameLockAppliesFromAnyIp() {
        givenAdminWithPassword("admin123");
        for (int i = 0; i < 5; i++) {
            failLogins("admin", 1, "198.51.100." + i);
        }

        assertThrows(LoginThrottledException.class,
                () -> service.login(new LoginCommand("admin", "admin123", "192.0.2.99")));
    }

    @Test
    void successfulLoginClearsUsernameFailures() {
        givenAdminWithPassword("admin123");
        failLogins("admin", 4, IP);
        service.login(new LoginCommand("admin", "admin123", IP));

        failLogins("admin", 4, IP);
        final LoginResult result = service.login(new LoginCommand("admin", "admin123", IP));

        assertEquals("jwt", result.accessToken());
    }

    @Test
    void unknownUsernamesCountTowardsTheirOwnLock() {
        when(repository.findByUsername("ghost")).thenReturn(Optional.empty());
        failLogins("ghost", 5, IP);

        assertThrows(LoginThrottledException.class,
                () -> service.login(new LoginCommand("ghost", "anything", IP)));
    }

    @Test
    void ipIsBlockedAfterTooManyFailuresAcrossDifferentUsernames() {
        when(repository.findByUsername(anyString())).thenReturn(Optional.empty());
        givenAdminWithPassword("admin123");
        for (int i = 0; i < 20; i++) {
            failLogins("user" + i, 1, IP);
        }

        final LoginThrottledException exception = assertThrows(LoginThrottledException.class,
                () -> service.login(new LoginCommand("admin", "admin123", IP)));

        assertEquals(WINDOW, exception.retryAfter());
    }

    @Test
    void otherIpsAreNotAffectedByABlockedIp() {
        when(repository.findByUsername(anyString())).thenReturn(Optional.empty());
        givenAdminWithPassword("admin123");
        for (int i = 0; i < 20; i++) {
            failLogins("user" + i, 1, IP);
        }

        final LoginResult result = service.login(new LoginCommand("admin", "admin123", "192.0.2.50"));

        assertEquals("jwt", result.accessToken());
    }

    @Test
    void lockIsLiftedOnceTheWindowExpires() {
        givenAdminWithPassword("admin123");
        failLogins("admin", 5, IP);
        attemptStore.expireAll();

        final LoginResult result = service.login(new LoginCommand("admin", "admin123", IP));

        assertEquals("jwt", result.accessToken());
    }

    private void failLogins(final String username, final int times, final String ip) {
        for (int i = 0; i < times; i++) {
            assertThrows(BusinessException.class, () -> service.login(new LoginCommand(username, "wrong-password", ip)));
        }
    }

    private NhanVienCredential givenAdminWithPassword(final String password) {
        final NhanVienCredential nhanvien = new NhanVienCredential(UUID.randomUUID(), "admin", "hash", VaiTro.ADMIN, TrangThaiNhanVien.ACTIVE);
        when(repository.findByUsername("admin")).thenReturn(Optional.of(nhanvien));
        when(passwordVerifier.matches(anyString(), org.mockito.ArgumentMatchers.eq("hash"))).thenReturn(false);
        when(passwordVerifier.matches(password, "hash")).thenReturn(true);
        when(tokenGenerator.generate(nhanvien)).thenReturn(new AccessToken("jwt", Duration.ofHours(1)));
        return nhanvien;
    }
}
