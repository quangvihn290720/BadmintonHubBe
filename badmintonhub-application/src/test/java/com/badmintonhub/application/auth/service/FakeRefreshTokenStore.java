package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.StoredRefreshToken;
import com.badmintonhub.application.auth.port.out.RefreshTokenStore;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

final class FakeRefreshTokenStore implements RefreshTokenStore {

    final Map<String, StoredRefreshToken> tokensByHash = new HashMap<>();
    final Map<String, String> currentHashByFamily = new HashMap<>();
    final Map<String, Duration> ttlByHash = new HashMap<>();

    @Override
    public void save(final StoredRefreshToken token, final Duration ttl) {
        tokensByHash.put(token.tokenHash(), token);
        ttlByHash.put(token.tokenHash(), ttl);
        currentHashByFamily.put(token.familyId(), token.tokenHash());
    }

    @Override
    public Optional<StoredRefreshToken> findByHash(final String tokenHash) {
        return Optional.ofNullable(tokensByHash.get(tokenHash));
    }

    @Override
    public Optional<String> currentTokenHash(final String familyId) {
        return Optional.ofNullable(currentHashByFamily.get(familyId));
    }

    @Override
    public void revokeFamily(final String familyId) {
        currentHashByFamily.remove(familyId);
    }
}
