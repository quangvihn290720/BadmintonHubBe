package com.badmintonhub.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryAccessTokenBlacklistTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-03T10:00:00Z"));
    private final InMemoryAccessTokenBlacklist blacklist = new InMemoryAccessTokenBlacklist(clock);

    @Test
    void revokedTokenIsRejectedUntilItWouldExpire() {
        blacklist.revoke("jti-1", Duration.ofMinutes(10));

        assertTrue(blacklist.isRevoked("jti-1"));
        assertFalse(blacklist.isRevoked("jti-2"));

        clock.advance(Duration.ofMinutes(10));
        assertFalse(blacklist.isRevoked("jti-1"));
    }
}
