package com.badmintonhub.adapter.out.redis.auth;

import com.badmintonhub.application.auth.port.out.AccessTokenBlacklist;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * {@code auth:access:revoked:<jti>} exists while a logged-out access token would still be valid; Redis drops it at expiry.
 */
@Component
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedisAccessTokenBlacklist implements AccessTokenBlacklist {

    private static final String KEY_PREFIX = "auth:access:revoked:";

    private final StringRedisTemplate redisTemplate;

    public RedisAccessTokenBlacklist(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void revoke(final String tokenId, final Duration ttl) {
        redisTemplate.opsForValue().set(KEY_PREFIX + tokenId, "1", ttl);
    }

    @Override
    public boolean isRevoked(final String tokenId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + tokenId));
    }
}
