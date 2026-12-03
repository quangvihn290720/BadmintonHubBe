package com.badmintonhub.application.auth.port.out;

import com.badmintonhub.application.auth.model.StoredRefreshToken;

import java.time.Duration;
import java.util.Optional;

public interface RefreshTokenStore {

    /** Stores the token for {@code ttl} and makes it the only usable token of its family. */
    void save(StoredRefreshToken token, Duration ttl);

    Optional<StoredRefreshToken> findByHash(String tokenHash);

    /** Hash of the family's usable token; empty once the family is revoked or expired. */
    Optional<String> currentTokenHash(String familyId);

    /** Ends the session: no token of the family can be used any more. */
    void revokeFamily(String familyId);
}
