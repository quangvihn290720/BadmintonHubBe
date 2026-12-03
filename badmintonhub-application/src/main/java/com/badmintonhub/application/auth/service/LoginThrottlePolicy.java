package com.badmintonhub.application.auth.service;

import java.time.Duration;
import java.util.Objects;

/**
 * Limits for failed logins: a username is locked after {@code maxFailuresPerUsername} failures
 * and a client IP after {@code maxFailuresPerIp} failures, each until {@code window} has passed
 * since that key's first failure.
 */
public record LoginThrottlePolicy(int maxFailuresPerUsername, int maxFailuresPerIp, Duration window) {

    public LoginThrottlePolicy {
        if (maxFailuresPerUsername < 1 || maxFailuresPerIp < 1) {
            throw new IllegalArgumentException("Login failure limits must be at least 1");
        }
        Objects.requireNonNull(window, "window");
        if (window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("Login throttle window must be positive");
        }
    }
}
