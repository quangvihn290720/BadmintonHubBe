package com.badmintonhub.config;

import com.badmintonhub.application.auth.port.out.AccessTokenBlacklist;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single-instance fallback when Redis is disabled. Entries are dropped once the token would have expired anyway.
 */
class InMemoryAccessTokenBlacklist implements AccessTokenBlacklist {

    private final Clock clock;
    private final Map<String, Instant> revokedUntil = new ConcurrentHashMap<>();

    InMemoryAccessTokenBlacklist(final Clock clock) {
        this.clock = clock;
    }

    @Override
    public void revoke(final String tokenId, final Duration ttl) {
        final Instant now = clock.instant();
        revokedUntil.values().removeIf(until -> !now.isBefore(until));
        revokedUntil.put(tokenId, now.plus(ttl));
    }

    @Override
    public boolean isRevoked(final String tokenId) {
        final Instant until = revokedUntil.get(tokenId);
        return until != null && clock.instant().isBefore(until);
    }
}
