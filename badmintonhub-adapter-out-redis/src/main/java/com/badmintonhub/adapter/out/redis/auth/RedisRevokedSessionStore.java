package com.badmintonhub.adapter.out.redis.auth;

import com.badmintonhub.application.auth.port.out.RevokedSessionStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;

/**
 * Danh sách phiên đã logout trong Redis: key {@code auth:session:revoked:<sid>} tự hết hạn cùng access token, nên
 * Redis không phình ra. Dùng chung giữa các instance backend.
 * <p>
 * Khi Redis lỗi thì không chặn logout và không chặn mọi request (fail-open): refresh token vẫn bị thu hồi trong
 * PostgreSQL, nên phiên vẫn chết hẳn khi access token hết hạn (mặc định 15 phút).
 */
@Component
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedisRevokedSessionStore implements RevokedSessionStore {

    private static final Logger log = LoggerFactory.getLogger(RedisRevokedSessionStore.class);
    private static final String KEY_PREFIX = "auth:session:revoked:";

    private final StringRedisTemplate redisTemplate;

    public RedisRevokedSessionStore(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void revoke(final UUID sessionId, final Duration ttl) {
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + sessionId, "1", ttl);
        } catch (final RuntimeException ex) {
            log.warn("Could not record revoked session in Redis; access tokens stay valid until they expire", ex);
        }
    }

    @Override
    public boolean isRevoked(final UUID sessionId) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + sessionId));
        } catch (final RuntimeException ex) {
            log.warn("Could not check revoked sessions in Redis; accepting token", ex);
            return false;
        }
    }
}
