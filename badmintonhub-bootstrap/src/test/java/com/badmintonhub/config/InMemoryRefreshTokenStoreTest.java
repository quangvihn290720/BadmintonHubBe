package com.badmintonhub.config;

import com.badmintonhub.application.auth.model.StoredRefreshToken;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InMemoryRefreshTokenStoreTest {

    private static final Duration TTL = Duration.ofDays(7);
    private static final StoredRefreshToken FIRST = new StoredRefreshToken("hash-1", UUID.randomUUID(), "family-1");

    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-03T10:00:00Z"));
    private final InMemoryRefreshTokenStore store = new InMemoryRefreshTokenStore(clock);

    @Test
    void savedTokenIsFoundAndCurrent() {
        store.save(FIRST, TTL);

        assertEquals(Optional.of(FIRST), store.findByHash("hash-1"));
        assertEquals(Optional.of("hash-1"), store.currentTokenHash("family-1"));
    }

    @Test
    void newerTokenOfSameFamilyBecomesCurrent() {
        store.save(FIRST, TTL);
        store.save(new StoredRefreshToken("hash-2", FIRST.nhanvienId(), "family-1"), TTL);

        assertEquals(Optional.of("hash-2"), store.currentTokenHash("family-1"));
        assertEquals(Optional.of(FIRST), store.findByHash("hash-1"));
    }

    @Test
    void revokedFamilyHasNoCurrentToken() {
        store.save(FIRST, TTL);

        store.revokeFamily("family-1");

        assertEquals(Optional.empty(), store.currentTokenHash("family-1"));
    }

    @Test
    void expiredTokenAndFamilyAreGone() {
        store.save(FIRST, TTL);
        clock.advance(TTL);

        assertEquals(Optional.empty(), store.findByHash("hash-1"));
        assertEquals(Optional.empty(), store.currentTokenHash("family-1"));
    }
}
