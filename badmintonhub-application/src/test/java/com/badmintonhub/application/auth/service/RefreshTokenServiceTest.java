package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.TokenSubject;
import com.badmintonhub.application.auth.port.out.RefreshTokenRepository;
import com.badmintonhub.application.auth.port.out.RevokedSessionStore;
import com.badmintonhub.domain.shared.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

        @Override
        public List<UUID> findActiveFamilyIds(final TokenSubject.SubjectType subjectType, final UUID subjectId,
                                              final Instant now) {
            return byHash.values().stream()
                    .filter(t -> t.subjectType() == subjectType && t.subjectId().equals(subjectId)
                            && t.revokedAt() == null && t.expiresAt().isAfter(now))
                    .map(StoredRefreshToken::familyId)
                    .distinct()
                    .toList();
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

    /**
     * Danh sách phiên bị thu hồi giả, ghi lại TTL được yêu cầu.
     */
    static class RecordingRevokedSessions implements RevokedSessionStore {
        final Map<UUID, Duration> revoked = new HashMap<>();

        @Override
        public void revoke(final UUID sessionId, final Duration ttl) {
            revoked.put(sessionId, ttl);
        }

        @Override
        public boolean isRevoked(final UUID sessionId) {
            return revoked.containsKey(sessionId);
        }
    }

    private static final Duration ACCESS_TTL = Duration.ofMinutes(15);

    private final TokenSubject subject = TokenSubject.customer(UUID.randomUUID(), "a@example.com");
    private final InMemoryRepo repo = new InMemoryRepo();
    private final RecordingRevokedSessions revokedSessions = new RecordingRevokedSessions();
    private final List<UUID> sessionIdsInAccessTokens = new ArrayList<>();
    private final RefreshTokenService service = new RefreshTokenService(repo,
            (type, id) -> Optional.of(subject),
            (s, sessionId) -> {
                sessionIdsInAccessTokens.add(sessionId);
                return new AccessToken("access-" + UUID.randomUUID(), ACCESS_TTL);
            },
            revokedSessions,
            Duration.ofDays(7),
            ACCESS_TTL,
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
    void accessTokensOfOneLoginShareTheRefreshFamilyAsSessionId() {
        final TokenPair first = service.issue(subject);
        service.refresh(first.refreshToken());

        assertEquals(2, sessionIdsInAccessTokens.size());
        assertNotNull(sessionIdsInAccessTokens.get(0));
        assertEquals(sessionIdsInAccessTokens.get(0), sessionIdsInAccessTokens.get(1));

        service.issue(subject);
        assertNotEquals(sessionIdsInAccessTokens.getFirst(), sessionIdsInAccessTokens.getLast(),
                "mỗi lần đăng nhập là một phiên riêng");
    }

    @Test
    void logoutRevokesTheSessionSoItsAccessTokensStopWorking() {
        final TokenPair pair = service.issue(subject);
        final UUID sessionId = sessionIdsInAccessTokens.getFirst();

        service.logout(pair.refreshToken());

        assertTrue(revokedSessions.isRevoked(sessionId));
        assertEquals(ACCESS_TTL, revokedSessions.revoked.get(sessionId));
    }

    @Test
    void refreshTokenReuseAlsoRevokesTheSession() {
        final TokenPair first = service.issue(subject);
        final UUID sessionId = sessionIdsInAccessTokens.getFirst();
        service.refresh(first.refreshToken());

        assertThrows(BusinessException.class, () -> service.refresh(first.refreshToken()));

        assertTrue(revokedSessions.isRevoked(sessionId));
    }

    @Test
    void logoutOfOneSessionLeavesOtherSessionsAlone() {
        final TokenPair laptop = service.issue(subject);
        service.issue(subject);
        final UUID phoneSession = sessionIdsInAccessTokens.getLast();

        service.logout(laptop.refreshToken());

        assertFalse(revokedSessions.isRevoked(phoneSession));
    }

    @Test
    void revokingAllSessionsOfAnAccountStopsEveryDevice() {
        final TokenPair laptop = service.issue(subject);
        final TokenPair phone = service.issue(subject);

        service.revokeAllSessions(subject.type(), subject.id());

        assertTrue(sessionIdsInAccessTokens.stream().allMatch(revokedSessions::isRevoked));
        assertThrows(BusinessException.class, () -> service.refresh(laptop.refreshToken()));
        assertThrows(BusinessException.class, () -> service.refresh(phone.refreshToken()));
    }

    @Test
    void unknownTokenRejected() {
        assertThrows(BusinessException.class, () -> service.refresh("not-a-token"));
    }
}
