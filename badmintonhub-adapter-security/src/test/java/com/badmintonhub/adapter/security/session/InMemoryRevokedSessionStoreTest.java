package com.badmintonhub.adapter.security.session;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRevokedSessionStoreTest {

    private Instant now = Instant.parse("2026-01-01T00:00:00Z");
    private final Clock clock = new Clock() {
        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(final ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    };
    private final InMemoryRevokedSessionStore store = new InMemoryRevokedSessionStore(clock);

    @Test
    void revokedSessionIsRememberedForTheGivenTtlOnly() {
        final UUID sessionId = UUID.randomUUID();
        store.revoke(sessionId, Duration.ofMinutes(15));

        now = now.plus(Duration.ofMinutes(14));
        assertTrue(store.isRevoked(sessionId));

        now = now.plus(Duration.ofMinutes(2));
        assertFalse(store.isRevoked(sessionId));
    }

    @Test
    void unknownSessionIsNotRevoked() {
        assertFalse(store.isRevoked(UUID.randomUUID()));
    }
}
