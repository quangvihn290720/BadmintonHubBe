package com.badmintonhub.application.auth.service;

import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Chống brute-force theo tài khoản: sau {@code maxFailures} lần sai trong {@code window}, tài khoản bị khóa đăng nhập
 * tạm thời trong {@code lockDuration} (bổ sung cho rate limit theo IP).
 */
public class LoginAttemptGuard {

    private record Attempts(int failures, Instant windowStart, Instant lockedUntil) {
    }

    private final int maxFailures;
    private final Duration window;
    private final Duration lockDuration;
    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    public LoginAttemptGuard(final int maxFailures,
                             final Duration window,
                             final Duration lockDuration,
                             final Clock clock) {
        this.maxFailures = maxFailures;
        this.window = Objects.requireNonNull(window);
        this.lockDuration = Objects.requireNonNull(lockDuration);
        this.clock = Objects.requireNonNull(clock);
    }

    public static LoginAttemptGuard disabled() {
        return new LoginAttemptGuard(Integer.MAX_VALUE, Duration.ofMinutes(1), Duration.ZERO, Clock.systemUTC());
    }

    public void ensureNotLocked(final String principal) {
        final Attempts current = attempts.get(key(principal));
        if (current != null && current.lockedUntil() != null && current.lockedUntil().isAfter(clock.instant())) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "Too many failed login attempts, try again later");
        }
    }

    public void recordFailure(final String principal) {
        final Instant now = clock.instant();
        attempts.compute(key(principal), (ignored, current) -> {
            if (current == null || current.windowStart().plus(window).isBefore(now)) {
                return new Attempts(1, now, null);
            }
            final int failures = current.failures() + 1;
            return new Attempts(failures,
                    current.windowStart(),
                    failures >= maxFailures ? now.plus(lockDuration) : current.lockedUntil());
        });
    }

    public void recordSuccess(final String principal) {
        attempts.remove(key(principal));
    }

    private String key(final String principal) {
        return principal == null ? "" : principal.trim().toLowerCase(Locale.ROOT);
    }
}
