package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.EmployeeCredential;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.EmployeeCredentialRepository;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.domain.employee.EmployeeStatus;
import com.badmintonhub.domain.employee.Role;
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

    private final EmployeeCredentialRepository repository = mock(EmployeeCredentialRepository.class);
    private final PasswordVerifier passwordVerifier = mock(PasswordVerifier.class);
    private final AccessTokenGenerator tokenGenerator = mock(AccessTokenGenerator.class);
    private final AuthApplicationService service = new AuthApplicationService(repository, passwordVerifier, tokenGenerator);

    @Test
    void loginReturnsTokenForValidActiveEmployee() {
        final EmployeeCredential employee = activeEmployee();
        when(repository.findByUsername("admin")).thenReturn(Optional.of(employee));
        when(passwordVerifier.matches("admin123", "hash")).thenReturn(true);
        when(tokenGenerator.generate(employee)).thenReturn(new AccessToken("jwt", Duration.ofHours(1)));

        final LoginResult result = service.login(new LoginCommand("admin", "admin123"));

        assertEquals("jwt", result.accessToken());
        assertEquals("Bearer", result.tokenType());
        assertEquals(3600, result.expiresIn());
        assertEquals(employee.id(), result.employeeId());
        assertEquals("admin", result.username());
        assertEquals("ADMIN", result.role());
    }

    @Test
    void loginRejectsInvalidCredentials() {
        when(repository.findByUsername("admin")).thenReturn(Optional.of(activeEmployee()));
        when(passwordVerifier.matches("wrong", "hash")).thenReturn(false);

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.login(new LoginCommand("admin", "wrong")));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    @Test
    void loginRejectsInactiveEmployee() {
        final EmployeeCredential inactive = new EmployeeCredential(UUID.randomUUID(), "admin", "hash", Role.ADMIN, EmployeeStatus.INACTIVE);
        when(repository.findByUsername("admin")).thenReturn(Optional.of(inactive));

        final BusinessException exception = assertThrows(BusinessException.class,
                () -> service.login(new LoginCommand("admin", "admin123")));

        assertEquals(ErrorCode.UNAUTHORIZED, exception.getErrorCode());
    }

    private static EmployeeCredential activeEmployee() {
        return new EmployeeCredential(UUID.randomUUID(), "admin", "hash", Role.ADMIN, EmployeeStatus.ACTIVE);
    }
}
