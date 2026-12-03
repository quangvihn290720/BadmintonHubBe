package com.badmintonhub.adapter.out.redis.auth;

import com.badmintonhub.application.auth.model.StoredRefreshToken;
import com.badmintonhub.application.auth.port.out.RefreshTokenStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Keys: {@code auth:refresh:token:<sha256>} -> {@code <nhanvienId>|<familyId>} (kept until expiry so reuse is detectable)
 * and {@code auth:refresh:family:<familyId>} -> hash of the family's only usable token. Deleting the family key ends the session.
 */
@Component
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedisRefreshTokenStore implements RefreshTokenStore {

    private static final String TOKEN_PREFIX = "auth:refresh:token:";
    private static final String FAMILY_PREFIX = "auth:refresh:family:";
    private static final String SEPARATOR = "|";

    private final StringRedisTemplate redisTemplate;

    public RedisRefreshTokenStore(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void save(final StoredRefreshToken token, final Duration ttl) {
        redisTemplate.opsForValue().set(TOKEN_PREFIX + token.tokenHash(), token.nhanvienId() + SEPARATOR + token.familyId(), ttl);
        redisTemplate.opsForValue().set(FAMILY_PREFIX + token.familyId(), token.tokenHash(), ttl);
    }

    @Override
    public Optional<StoredRefreshToken> findByHash(final String tokenHash) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(TOKEN_PREFIX + tokenHash)).map(value -> {
            final int separator = value.indexOf(SEPARATOR);
            return new StoredRefreshToken(tokenHash, UUID.fromString(value.substring(0, separator)), value.substring(separator + 1));
        });
    }

    @Override
    public Optional<String> currentTokenHash(final String familyId) {
        return Optional.ofNullable(redisTemplate.opsForValue().get(FAMILY_PREFIX + familyId));
    }

    @Override
    public void revokeFamily(final String familyId) {
        redisTemplate.delete(FAMILY_PREFIX + familyId);
    }
}
