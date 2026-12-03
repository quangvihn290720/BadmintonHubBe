package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.port.out.AccessTokenBlacklist;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

final class FakeAccessTokenBlacklist implements AccessTokenBlacklist {

    final Map<String, Duration> revoked = new HashMap<>();

    @Override
    public void revoke(final String tokenId, final Duration ttl) {
        revoked.put(tokenId, ttl);
    }

    @Override
    public boolean isRevoked(final String tokenId) {
        return revoked.containsKey(tokenId);
    }
}
