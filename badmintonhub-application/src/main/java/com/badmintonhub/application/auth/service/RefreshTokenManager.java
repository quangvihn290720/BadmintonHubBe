package com.badmintonhub.application.auth.service;

import com.badmintonhub.application.auth.model.StoredRefreshToken;
import com.badmintonhub.application.auth.port.out.RefreshTokenStore;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Issues, rotates and revokes opaque refresh tokens.
 * <ul>
 *   <li>Tokens are 256 random bits; the store keeps only their SHA-256 hash, so a leaked store yields no usable token.</li>
 *   <li>Each rotation replaces the token: the old one stops working (one-time use).</li>
 *   <li>Presenting a token that was already rotated means two parties hold it (it was stolen), so the whole
 *       family - every token of that login - is revoked and both the thief and the user must log in again.</li>
 * </ul>
 */
public class RefreshTokenManager {

    private static final System.Logger LOG = System.getLogger(RefreshTokenManager.class.getName());
    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenStore store;
    private final Duration ttl;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenManager(final RefreshTokenStore store, final Duration ttl) {
        this.store = store;
        this.ttl = ttl;
    }

    /** Starts a new session (token family) for a fresh login. */
    public IssuedRefreshToken issue(final UUID nhanvienId) {
        return issueInFamily(nhanvienId, UUID.randomUUID().toString());
    }

    /** Exchanges a valid refresh token for a new one; the presented token is spent. */
    public RotatedRefreshToken rotate(final String rawToken) {
        final StoredRefreshToken stored = store.findByHash(hash(rawToken)).orElseThrow(RefreshTokenManager::invalidToken);
        final boolean isCurrent = store.currentTokenHash(stored.familyId()).map(stored.tokenHash()::equals).orElse(false);
        if (!isCurrent) {
            // Spent token or revoked family. If the family is still alive this is a replay of a stolen token.
            store.revokeFamily(stored.familyId());
            LOG.log(System.Logger.Level.WARNING, "Refresh token reuse detected for nhanvien {0}; session {1} revoked",
                    stored.nhanvienId(), stored.familyId());
            throw invalidToken();
        }
        return new RotatedRefreshToken(stored.nhanvienId(), issueInFamily(stored.nhanvienId(), stored.familyId()));
    }

    /** Ends the session the token belongs to; unknown tokens are ignored. */
    public void revoke(final String rawToken) {
        store.findByHash(hash(rawToken)).ifPresent(stored -> store.revokeFamily(stored.familyId()));
    }

    static String hash(final String rawToken) {
        try {
            final byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (final NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by every Java platform", exception);
        }
    }

    private IssuedRefreshToken issueInFamily(final UUID nhanvienId, final String familyId) {
        final byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        final String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        store.save(new StoredRefreshToken(hash(rawToken), nhanvienId, familyId), ttl);
        return new IssuedRefreshToken(rawToken, ttl);
    }

    private static BusinessException invalidToken() {
        return new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid refresh token");
    }
}
