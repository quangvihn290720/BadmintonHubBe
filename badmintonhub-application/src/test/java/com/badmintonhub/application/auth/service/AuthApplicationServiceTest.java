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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthApplicationServiceTest {

    private final NhanVienCredentialRepository repository = mock(NhanVienCredentialRepository.class);
    private final PasswordVerifier passwordVerifier = mock(PasswordVerifier.class);
    private final AccessTokenGenerator tokenGenerator = mock(AccessTokenGenerator.class);
    private final AuthApplicationService service =
            new AuthApplicationService(repository, passwordVerifier, tokenGenerator);

    @Test
    void loginReturnsTokenForValidActiveNhanVien() {
        final NhanVienCredential nhanvien = activeNhanVien();
        when(repository.findByUsername("admin")).thenReturn(Optional.of(nhanvien));
        when(passwordVerifier.matches("admin123", "hash")).thenReturn(true);
        when(tokenGenerator.generate(nhanvien)).thenReturn(new AccessToken("jwt", Duration.ofHours(1)));

        final LoginResult result = service.login(new LoginCommand("admin", "admin123"));

        assertEquals("jwt", result.accessToken());
        assertEquals("Bearer", result.tokenType());
        assertEquals(3600, result.expiresIn());
        assertEquals(nhanvien.id(), result.nhanvienId());
        assertEquals("admin", result.username());
        assertEquals("ADMIN", result.role());
    }

    @Test
    void loginRejectsInvalidCredentials() {
        when(repository.findByUsername("admin")).thenReturn(Optional.of(activeNhanVien()));
        when(passwordVerifier.matches("wrong", "hash")).thenReturn(false);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.login(new LoginCommand("admin", "wrong")));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    @Test
    void loginRejectsInactiveNhanVien() {
        final NhanVienCredential inactive =
                new NhanVienCredential(UUID.randomUUID(), "admin", "hash", VaiTro.ADMIN, TrangThaiNhanVien.INACTIVE);
        when(repository.findByUsername("admin")).thenReturn(Optional.of(inactive));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.login(new LoginCommand("admin", "admin123")));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    private static NhanVienCredential activeNhanVien() {
        return new NhanVienCredential(UUID.randomUUID(), "admin", "hash", VaiTro.ADMIN, TrangThaiNhanVien.ACTIVE);
    }
}


