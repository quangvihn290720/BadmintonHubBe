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
 * Chống brute-force: sau {@code maxFailures} lần sai trong {@code window}, cặp (tài khoản, IP client) bị khóa đăng nhập
 * tạm thời trong {@code lockDuration} (bổ sung cho rate limit theo IP).
 * <p>
 * Khóa theo cặp chứ không theo riêng tài khoản: nếu chỉ khóa theo tài khoản, bất kỳ ai cố ý nhập sai 5 lần cũng khóa được
 * admin thật (tấn công từ chối dịch vụ). Kẻ đoán mật khẩu chỉ tự khóa chính IP của mình; chủ tài khoản ở IP khác vẫn
 * đăng nhập được.
 */
public class LoginAttemptGuard {

    private record Attempts(int failures, Instant windowStart, Instant lockedUntil) {
    }

    private final int maxFailures;
    private final Duration window;
    private final Duration lockDuration;
    private final Clock clock;
    private final boolean perAccountOnly;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    public LoginAttemptGuard(final int maxFailures,
                             final Duration window,
                             final Duration lockDuration,
                             final Clock clock) {
        this(maxFailures, window, lockDuration, clock, false);
    }

    /**
     * @param perAccountOnly {@code true} chỉ cho stack demo lỗ hổng: khóa theo riêng tài khoản (hành vi cũ, có lỗi DoS)
     */
    public LoginAttemptGuard(final int maxFailures,
                             final Duration window,
                             final Duration lockDuration,
                             final Clock clock,
                             final boolean perAccountOnly) {
        this.perAccountOnly = perAccountOnly;
        this.maxFailures = maxFailures;
        this.window = Objects.requireNonNull(window);
        this.lockDuration = Objects.requireNonNull(lockDuration);
        this.clock = Objects.requireNonNull(clock);
    }

    public static LoginAttemptGuard disabled() {
        return new LoginAttemptGuard(Integer.MAX_VALUE, Duration.ofMinutes(1), Duration.ZERO, Clock.systemUTC());
    }

    public void ensureNotLocked(final String principal, final String clientIp) {
        final Attempts current = attempts.get(key(principal, clientIp));
        if (current != null && current.lockedUntil() != null && current.lockedUntil().isAfter(clock.instant())) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "Too many failed login attempts, try again later");
        }
    }

    public void recordFailure(final String principal, final String clientIp) {
        final Instant now = clock.instant();
        attempts.compute(key(principal, clientIp), (ignored, current) -> {
            if (current == null || current.windowStart().plus(window).isBefore(now)) {
                return new Attempts(1, now, null);
            }
            final int failures = current.failures() + 1;
            return new Attempts(failures,
                    current.windowStart(),
                    failures >= maxFailures ? now.plus(lockDuration) : current.lockedUntil());
        });
    }

    public void recordSuccess(final String principal, final String clientIp) {
        attempts.remove(key(principal, clientIp));
    }

    private String key(final String principal, final String clientIp) {
        final String account = principal == null ? "" : principal.trim().toLowerCase(Locale.ROOT);
        if (perAccountOnly) {
            return account;
        }
        final String ip = clientIp == null || clientIp.isBlank() ? "unknown" : clientIp.trim();
        return account + "|" + ip;
    }
}
