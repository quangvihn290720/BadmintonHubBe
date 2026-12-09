package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.TokenSubject;
import com.badmintonhub.application.auth.port.out.RefreshTokenRepository;
import com.badmintonhub.domain.shared.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RefreshTokenServiceTest {

    /**
     * Repository giả trong bộ nhớ.
     */
    static class InMemoryRepo implements RefreshTokenRepository {
        final Map<String, StoredRefreshToken> byHash = new HashMap<>();

        @Override
        public void save(final StoredRefreshToken token) {
            byHash.put(token.tokenHash(), token);
        }

        @Override
        public Optional<StoredRefreshToken> findByHash(final String tokenHash) {
            return Optional.ofNullable(byHash.get(tokenHash));
        }

        @Override
        public boolean revokeIfActive(final String tokenHash, final UUID replacedBy, final Instant now) {
            final StoredRefreshToken t = byHash.get(tokenHash);
            if (t == null || t.revokedAt() != null) {
                return false;
            }
            byHash.put(tokenHash, revoked(t, now));
            return true;
        }

        @Override
        public void revokeFamily(final UUID familyId, final Instant now) {
            byHash.replaceAll((h, t) -> t.familyId().equals(familyId) && t.revokedAt() == null ? revoked(t, now) : t);
        }

        private static StoredRefreshToken revoked(final StoredRefreshToken t, final Instant now) {
            return new StoredRefreshToken(t.id(),
                    t.tokenHash(),
                    t.familyId(),
                    t.subjectType(),
                    t.subjectId(),
                    t.expiresAt(),
                    now);
        }
    }

    private final TokenSubject subject = TokenSubject.customer(UUID.randomUUID(), "a@example.com");
    private final InMemoryRepo repo = new InMemoryRepo();
    private final RefreshTokenService service = new RefreshTokenService(repo,
            (type, id) -> Optional.of(subject),
            s -> new AccessToken("access-" + UUID.randomUUID(), Duration.ofMinutes(15)),
            Duration.ofDays(7),
            Clock.systemUTC());

    @Test
    void rotationIssuesNewTokenAndReuseRevokesWholeFamily() {
        final TokenPair first = service.issue(subject);
        final TokenPair second = service.refresh(first.refreshToken());
        assertNotEquals(first.refreshToken(), second.refreshToken());

        assertThrows(BusinessException.class, () -> service.refresh(first.refreshToken()));
        assertThrows(BusinessException.class, () -> service.refresh(second.refreshToken()));
    }

    @Test
    void logoutRevokesToken() {
        final TokenPair pair = service.issue(subject);
        service.logout(pair.refreshToken());
        assertThrows(BusinessException.class, () -> service.refresh(pair.refreshToken()));
    }

    @Test
    void unknownTokenRejected() {
        assertThrows(BusinessException.class, () -> service.refresh("not-a-token"));
    }
}
