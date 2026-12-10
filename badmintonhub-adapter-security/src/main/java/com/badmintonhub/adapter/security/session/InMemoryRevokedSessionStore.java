package com.badmintonhub.adapter.security.session;

import com.badmintonhub.application.auth.port.out.RevokedSessionStore;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Danh sách phiên bị thu hồi trong bộ nhớ, dùng khi tắt Redis (chạy một instance). Có nhiều instance thì phải dùng
 * Redis để logout ở instance này có hiệu lực ở instance khác.
 */
public class InMemoryRevokedSessionStore implements RevokedSessionStore {

    private final Map<UUID, Instant> revokedUntil = new ConcurrentHashMap<>();
    private final Clock clock;

    public InMemoryRevokedSessionStore(final Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void revoke(final UUID sessionId, final Duration ttl) {
        final Instant now = clock.instant();
        revokedUntil.values().removeIf(until -> !until.isAfter(now));
        revokedUntil.merge(sessionId, now.plus(ttl), (a, b) -> a.isAfter(b) ? a : b);
    }

    @Override
    public boolean isRevoked(final UUID sessionId) {
        final Instant until = revokedUntil.get(sessionId);
        return until != null && until.isAfter(clock.instant());
    }
}
