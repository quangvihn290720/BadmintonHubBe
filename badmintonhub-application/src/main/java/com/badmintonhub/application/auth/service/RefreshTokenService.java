package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.TokenSubject;
import com.badmintonhub.application.auth.port.in.RefreshTokenUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.RefreshTokenRepository;
import com.badmintonhub.application.auth.port.out.RefreshTokenRepository.StoredRefreshToken;
import com.badmintonhub.application.auth.port.out.RevokedSessionStore;
import com.badmintonhub.application.auth.port.out.TokenSubjectResolver;
import com.badmintonhub.application.shared.SecureTokens;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Refresh token dạng opaque (không phải JWT), chỉ lưu SHA-256 trong DB. Rotation: mỗi lần refresh thu hồi token cũ và
 * cấp token mới cùng "family". Reuse detection: nếu một token đã thu hồi bị dùng lại -> thu hồi toàn bộ family (nghi bị
 * đánh cắp).
 * <p>
 * Family cũng là id phiên đăng nhập: access token mang claim {@code sid} = family. Khi family bị thu hồi (logout, reuse,
 * tài khoản bị khóa) thì phiên được ghi vào {@link RevokedSessionStore} trong suốt thời gian sống của access token, để
 * access token đã cấp cũng hết dùng được ngay thay vì còn sống đến khi hết hạn.
 */
public class RefreshTokenService implements RefreshTokenUseCase {

    private final RefreshTokenRepository repository;
    private final TokenSubjectResolver subjectResolver;
    private final AccessTokenGenerator accessTokenGenerator;
    private final RevokedSessionStore revokedSessions;
    private final Duration refreshTtl;
    private final Duration accessTtl;
    private final Clock clock;

    public RefreshTokenService(final RefreshTokenRepository repository,
                               final TokenSubjectResolver subjectResolver,
                               final AccessTokenGenerator accessTokenGenerator,
                               final RevokedSessionStore revokedSessions,
                               final Duration refreshTtl,
                               final Duration accessTtl,
                               final Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.subjectResolver = Objects.requireNonNull(subjectResolver);
        this.accessTokenGenerator = Objects.requireNonNull(accessTokenGenerator);
        this.revokedSessions = Objects.requireNonNull(revokedSessions);
        this.refreshTtl = Objects.requireNonNull(refreshTtl);
        this.accessTtl = Objects.requireNonNull(accessTtl);
        this.clock = Objects.requireNonNull(clock);
    }

    public TokenPair issue(final TokenSubject subject) {
        return issueInFamily(subject, UUID.randomUUID(), UUID.randomUUID());
    }

    @Override
    public TokenPair refresh(final String rawRefreshToken) {
        final Instant now = clock.instant();
        final StoredRefreshToken stored = find(rawRefreshToken);

        if (stored.revokedAt() != null) {
            revokeSession(stored.familyId(), now);
            throw invalid();
        }
        if (!stored.expiresAt().isAfter(now)) {
            throw invalid();
        }

        final UUID newId = UUID.randomUUID();
        if (!repository.revokeIfActive(stored.tokenHash(), newId, now)) {
            revokeSession(stored.familyId(), now);
            throw invalid();
        }

        final TokenSubject subject = subjectResolver.resolveActive(stored.subjectType(), stored.subjectId())
                .orElseThrow(() -> {
                    revokeSession(stored.familyId(), now);
                    return invalid();
                });
        return issueInFamily(subject, stored.familyId(), newId);
    }

    @Override
    public void logout(final String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        repository.findByHash(SecureTokens.sha256(rawRefreshToken))
                .ifPresent(stored -> revokeSession(stored.familyId(), clock.instant()));
    }

    /**
     * Thu hồi mọi phiên của một tài khoản (ví dụ khi tài khoản bị khóa).
     */
    public void revokeAllSessions(final TokenSubject.SubjectType subjectType, final UUID subjectId) {
        final Instant now = clock.instant();
        repository.findActiveFamilyIds(subjectType, subjectId, now)
                .forEach(familyId -> revokeSession(familyId, now));
    }

    private void revokeSession(final UUID familyId, final Instant now) {
        repository.revokeFamily(familyId, now);
        revokedSessions.revoke(familyId, accessTtl);
    }

    private TokenPair issueInFamily(final TokenSubject subject, final UUID familyId, final UUID tokenId) {
        final String raw = SecureTokens.newToken();
        final Instant now = clock.instant();
        repository.save(new StoredRefreshToken(tokenId,
                SecureTokens.sha256(raw),
                familyId,
                subject.type(),
                subject.id(),
                now.plus(refreshTtl),
                null));
        final AccessToken access = accessTokenGenerator.generate(subject, familyId);
        return new TokenPair(access.value(), "Bearer", access.expiresIn().toSeconds(), raw, refreshTtl.toSeconds(),
                subject.id(), subject.username(), subject.role());
    }

    private StoredRefreshToken find(final String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank() || rawRefreshToken.length() > 200) {
            throw invalid();
        }
        return repository.findByHash(SecureTokens.sha256(rawRefreshToken)).orElseThrow(this::invalid);
    }

    private BusinessException invalid() {
        return new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid refresh token");
    }
}
