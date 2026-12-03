package com.badmintonhub.application.auth.service;

import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.time.Duration;

/**
 * Raised when a login is refused because its username or client IP has too many recent failures.
 */
public class LoginThrottledException extends BusinessException {

    private final Duration retryAfter;

    public LoginThrottledException(final Duration retryAfter) {
        super(ErrorCode.TOO_MANY_REQUESTS, "Too many failed login attempts. Try again in " + Math.max(1, retryAfter.toSeconds()) + " seconds.");
        this.retryAfter = retryAfter;
    }

    public Duration retryAfter() {
        return retryAfter;
    }
}
