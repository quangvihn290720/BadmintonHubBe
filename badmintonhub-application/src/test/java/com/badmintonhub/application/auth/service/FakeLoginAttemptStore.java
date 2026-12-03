package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.port.out.LoginAttemptStore;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Minimal in-test store: counts failures per key and remembers the window the first failure opened.
 */
final class FakeLoginAttemptStore implements LoginAttemptStore {

    private final Map<String, Long> failures = new HashMap<>();
    private final Map<String, Duration> windows = new HashMap<>();

    @Override
    public long failureCount(final String key) {
        return failures.getOrDefault(key, 0L);
    }

    @Override
    public long recordFailure(final String key, final Duration window) {
        windows.putIfAbsent(key, window);
        return failures.merge(key, 1L, Long::sum);
    }

    @Override
    public Duration timeUntilReset(final String key) {
        return windows.getOrDefault(key, Duration.ZERO);
    }

    @Override
    public void reset(final String key) {
        failures.remove(key);
        windows.remove(key);
    }

    /** Simulates the window running out for every key. */
    void expireAll() {
        failures.clear();
        windows.clear();
    }
}
