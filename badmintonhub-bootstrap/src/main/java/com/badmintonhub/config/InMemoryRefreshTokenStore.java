package com.badmintonhub.config;

import com.badmintonhub.application.auth.model.StoredRefreshToken;
import com.badmintonhub.application.auth.port.out.RefreshTokenStore;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Single-instance fallback when Redis is disabled. Sessions are lost on restart, so users log in again.
 */
class InMemoryRefreshTokenStore implements RefreshTokenStore {

    private final Clock clock;
    private final Map<String, Expiring<StoredRefreshToken>> tokens = new ConcurrentHashMap<>();
    private final Map<String, Expiring<String>> currentByFamily = new ConcurrentHashMap<>();

    InMemoryRefreshTokenStore(final Clock clock) {
        this.clock = clock;
    }

    @Override
    public void save(final StoredRefreshToken token, final Duration ttl) {
        final Instant now = clock.instant();
        tokens.values().removeIf(entry -> entry.hasExpired(now));
        currentByFamily.values().removeIf(entry -> entry.hasExpired(now));
        final Instant expiresAt = now.plus(ttl);
        tokens.put(token.tokenHash(), new Expiring<>(token, expiresAt));
        currentByFamily.put(token.familyId(), new Expiring<>(token.tokenHash(), expiresAt));
    }

    @Override
    public Optional<StoredRefreshToken> findByHash(final String tokenHash) {
        return live(tokens.get(tokenHash));
    }

    @Override
    public Optional<String> currentTokenHash(final String familyId) {
        return live(currentByFamily.get(familyId));
    }

    @Override
    public void revokeFamily(final String familyId) {
        currentByFamily.remove(familyId);
    }

    private <T> Optional<T> live(final Expiring<T> entry) {
        return entry == null || entry.hasExpired(clock.instant()) ? Optional.empty() : Optional.of(entry.value());
    }

    private record Expiring<T>(T value, Instant expiresAt) {

        boolean hasExpired(final Instant now) {
            return !now.isBefore(expiresAt);
        }
    }
}
