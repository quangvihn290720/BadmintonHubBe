package com.badmintonhub.adapter.security.ratelimit;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bộ đếm cửa sổ cố định trong bộ nhớ (đủ cho 1 instance). Trả về số giây cần chờ nếu vượt giới hạn, 0 nếu cho phép.
 */
class FixedWindowRateLimiter {

    private record Window(long startMillis, int count) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final Clock clock;

    FixedWindowRateLimiter(final Clock clock) {
        this.clock = clock;
    }

    long tryAcquire(final String key, final int limit, final Duration period) {
        final long now = clock.millis();
        final long periodMillis = period.toMillis();
        final Window updated = windows.compute(key, (ignored, current) -> {
            if (current == null || now - current.startMillis() >= periodMillis) {
                return new Window(now, 1);
            }
            return new Window(current.startMillis(), current.count() + 1);
        });
        if (windows.size() > 100_000) {
            windows.entrySet().removeIf(entry -> now - entry.getValue().startMillis() >= periodMillis);
        }
        if (updated.count() <= limit) {
            return 0;
        }
        return Math.max(1, (updated.startMillis() + periodMillis - now + 999) / 1000);
    }
}
