package com.badmintonhub.application.customer;

import com.badmintonhub.application.admin.port.out.PasswordHashPort;
import com.badmintonhub.application.auth.port.out.PasswordVerifier;
import com.badmintonhub.application.auth.service.LoginAttemptGuard;
import com.badmintonhub.application.auth.service.RefreshTokenService;
import com.badmintonhub.application.customer.port.out.CustomerAccountRepository;
import com.badmintonhub.application.customer.port.out.EmailVerificationTokenRepository;
import com.badmintonhub.application.customer.service.CustomerAuthApplicationService;
import com.badmintonhub.application.shared.DomainEventPublisher;
import com.badmintonhub.domain.shared.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class CustomerAuthTimingTest {

    @Test
    void unknownEmailIsCheckedAgainstAHashFromTheConfiguredHasher() {
        // Tiền tố "cost12:" đóng vai tham số chi phí của bộ băm đang cấu hình.
        final PasswordHashPort hasher = raw -> "cost12:" + raw;
        final List<String> checkedHashes = new ArrayList<>();
        final PasswordVerifier verifier = (raw, hash) -> {
            checkedHashes.add(hash);
            return false;
        };
        final CustomerAuthApplicationService service = new CustomerAuthApplicationService(
                mock(CustomerAccountRepository.class),
                mock(EmailVerificationTokenRepository.class),
                hasher,
                verifier,
                mock(RefreshTokenService.class),
                LoginAttemptGuard.disabled(),
                mock(DomainEventPublisher.class),
                Duration.ofHours(24),
                Clock.systemUTC());

        assertThrows(BusinessException.class, () -> service.login("nobody@example.com", "whatever1", "1.2.3.4"));

        assertEquals(1, checkedHashes.size());
        assertTrue(checkedHashes.getFirst().startsWith("cost12:"), checkedHashes.getFirst());
    }
}
