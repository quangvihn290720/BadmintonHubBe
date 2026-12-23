package com.badmintonhub.application.auth.port.out;

import com.badmintonhub.application.auth.model.TokenSubject;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository {

    record StoredRefreshToken(UUID id, String tokenHash, UUID familyId, TokenSubject.SubjectType subjectType,
                              UUID subjectId,
                              Instant expiresAt, Instant revokedAt) {
    }

    void save(StoredRefreshToken token);

    Optional<StoredRefreshToken> findByHash(String tokenHash);

    /**
     * Thu hồi nguyên tử: chỉ thành công nếu token chưa bị thu hồi (chống dùng lại đồng thời).
     */
    boolean revokeIfActive(String tokenHash, UUID replacedBy, Instant now);

    void revokeFamily(UUID familyId, Instant now);

    /**
     * Các phiên còn refresh token dùng được của một tài khoản.
     */
    List<UUID> findActiveFamilyIds(TokenSubject.SubjectType subjectType, UUID subjectId, Instant now);
}
