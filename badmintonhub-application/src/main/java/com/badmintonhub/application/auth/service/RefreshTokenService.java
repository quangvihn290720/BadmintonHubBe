package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.TokenSubject;
import com.badmintonhub.application.auth.port.in.RefreshTokenUseCase;
import com.badmintonhub.application.auth.port.out.AccessTokenGenerator;
import com.badmintonhub.application.auth.port.out.RefreshTokenRepository;
import com.badmintonhub.application.auth.port.out.RefreshTokenRepository.StoredRefreshToken;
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
 */
public class RefreshTokenService implements RefreshTokenUseCase {

    private final RefreshTokenRepository repository;
    private final TokenSubjectResolver subjectResolver;
    private final AccessTokenGenerator accessTokenGenerator;
    private final Duration refreshTtl;
    private final Clock clock;

    public RefreshTokenService(final RefreshTokenRepository repository,
                               final TokenSubjectResolver subjectResolver,
                               final AccessTokenGenerator accessTokenGenerator,
                               final Duration refreshTtl,
                               final Clock clock) {
        this.repository = Objects.requireNonNull(repository);
        this.subjectResolver = Objects.requireNonNull(subjectResolver);
        this.accessTokenGenerator = Objects.requireNonNull(accessTokenGenerator);
        this.refreshTtl = Objects.requireNonNull(refreshTtl);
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
            repository.revokeFamily(stored.familyId(), now);
            throw invalid();
        }
        if (!stored.expiresAt().isAfter(now)) {
            throw invalid();
        }

        final UUID newId = UUID.randomUUID();
        if (!repository.revokeIfActive(stored.tokenHash(), newId, now)) {
            repository.revokeFamily(stored.familyId(), now);
            throw invalid();
        }

        final TokenSubject subject = subjectResolver.resolveActive(stored.subjectType(), stored.subjectId())
                .orElseThrow(() -> {
                    repository.revokeFamily(stored.familyId(), now);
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
                .ifPresent(stored -> repository.revokeFamily(stored.familyId(), clock.instant()));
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
        final AccessToken access = accessTokenGenerator.generate(subject);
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
