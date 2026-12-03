package com.badmintonhub.application.auth.port.out;

import java.time.Duration;

/**
 * Counts failed login attempts per key (for example a username or a client IP) inside a sliding-off window.
 * The window starts at the first failure and the counter disappears when it runs out.
 */
public interface LoginAttemptStore {

    /** Failures recorded for the key in its current window; 0 when none. */
    long failureCount(String key);

    /** Adds one failure; the first failure of a window starts a window of the given length. Returns the new count. */
    long recordFailure(String key, Duration window);

    /** Time left until the key's failures are forgotten; {@link Duration#ZERO} when none are recorded. */
    Duration timeUntilReset(String key);

    /** Forgets every failure recorded for the key. */
    void reset(String key);
}
