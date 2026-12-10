package com.badmintonhub.application.auth.service;

import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginAttemptGuardTest {

    private static final String ATTACKER_IP = "203.0.113.66";
    private static final String OWNER_IP = "198.51.100.7";

    private final LoginAttemptGuard guard = new LoginAttemptGuard(5, Duration.ofMinutes(15), Duration.ofMinutes(15),
            Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC));

    @Test
    void fiveFailuresLockThatAccountFromThatIp() {
        failFive("staff:admin", ATTACKER_IP);

        final BusinessException exception =
                assertThrows(BusinessException.class, () -> guard.ensureNotLocked("staff:admin", ATTACKER_IP));
        assertEquals(ErrorCode.TOO_MANY_REQUESTS, exception.getErrorCode());
    }

    @Test
    void attackerCannotLockTheOwnerOutFromAnotherIp() {
        failFive("staff:admin", ATTACKER_IP);

        assertDoesNotThrow(() -> guard.ensureNotLocked("staff:admin", OWNER_IP));
    }

    @Test
    void demoPerAccountLockLetsAnAttackerLockTheOwnerOut() {
        final LoginAttemptGuard vulnerable = new LoginAttemptGuard(5, Duration.ofMinutes(15), Duration.ofMinutes(15),
                Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC), true);
        for (int i = 0; i < 5; i++) {
            vulnerable.recordFailure("staff:admin", ATTACKER_IP);
        }

        assertThrows(BusinessException.class, () -> vulnerable.ensureNotLocked("staff:admin", OWNER_IP));
    }

    @Test
    void lockIgnoresUsernameCase() {
        failFive("staff:ADMIN", ATTACKER_IP);

        assertThrows(BusinessException.class, () -> guard.ensureNotLocked("staff:admin", ATTACKER_IP));
    }

    @Test
    void successFromOneIpDoesNotUnlockAnotherIp() {
        failFive("staff:admin", ATTACKER_IP);

        guard.recordSuccess("staff:admin", OWNER_IP);

        assertThrows(BusinessException.class, () -> guard.ensureNotLocked("staff:admin", ATTACKER_IP));
    }

    @Test
    void unknownIpIsStillCounted() {
        failFive("staff:admin", null);

        assertThrows(BusinessException.class, () -> guard.ensureNotLocked("staff:admin", null));
        assertDoesNotThrow(() -> guard.ensureNotLocked("staff:admin", OWNER_IP));
    }

    private void failFive(final String principal, final String ip) {
        for (int i = 0; i < 5; i++) {
            guard.recordFailure(principal, ip);
        }
    }
}
