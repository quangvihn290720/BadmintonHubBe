package com.badmintonhub.application.auth.port.out;

import java.time.Duration;

/**
 * Access tokens (by JWT id) that were logged out before they expired.
 */
public interface AccessTokenBlacklist {

    /** Rejects the token from now on; the entry may be forgotten after {@code ttl}, when the token expires anyway. */
    void revoke(String tokenId, Duration ttl);

    boolean isRevoked(String tokenId);
}
