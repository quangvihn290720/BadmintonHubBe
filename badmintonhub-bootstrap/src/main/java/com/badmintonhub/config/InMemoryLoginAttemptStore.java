package com.badmintonhub.config;

import com.badmintonhub.application.auth.port.out.LoginAttemptStore;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single-instance fallback used when Redis is disabled (prod-free): same fixed-window semantics
 * as the Redis store, but counters live in this JVM and are lost on restart.
 */
class InMemoryLoginAttemptStore implements LoginAttemptStore {

    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    InMemoryLoginAttemptStore(final Clock clock) {
        this.clock = clock;
    }

    @Override
    public long failureCount(final String key) {
        final Window window = liveWindow(key);
        return window == null ? 0 : window.failures();
    }

    @Override
    public long recordFailure(final String key, final Duration length) {
        final Instant now = clock.instant();
        return windows.compute(key, (ignored, current) -> current == null || current.hasEnded(now)
                ? new Window(1, now.plus(length))
                : new Window(current.failures() + 1, current.endsAt())).failures();
    }

    @Override
    public Duration timeUntilReset(final String key) {
        final Window window = liveWindow(key);
        return window == null ? Duration.ZERO : Duration.between(clock.instant(), window.endsAt());
    }

    @Override
    public void reset(final String key) {
        windows.remove(key);
    }

    private Window liveWindow(final String key) {
        final Instant now = clock.instant();
        // Drop the ended window so the map does not grow with every username an attacker tries.
        final Window window = windows.computeIfPresent(key, (ignored, current) -> current.hasEnded(now) ? null : current);
        return window;
    }

    private record Window(long failures, Instant endsAt) {

        boolean hasEnded(final Instant now) {
            return !now.isBefore(endsAt);
        }
    }
}
