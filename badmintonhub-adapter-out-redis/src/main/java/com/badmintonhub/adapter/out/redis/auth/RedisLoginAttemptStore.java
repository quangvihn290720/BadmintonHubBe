package com.badmintonhub.adapter.out.redis.auth;

import com.badmintonhub.application.auth.port.out.LoginAttemptStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Fixed-window failure counter in Redis: INCR the key and give it a TTL on the first failure.
 * When the TTL runs out Redis deletes the key, which lifts the lock. Shared by every app instance.
 */
@Component
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedisLoginAttemptStore implements LoginAttemptStore {

    private static final String KEY_PREFIX = "auth:login:failures:";

    private final StringRedisTemplate redisTemplate;

    public RedisLoginAttemptStore(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public long failureCount(final String key) {
        final String value = redisTemplate.opsForValue().get(KEY_PREFIX + key);
        return value == null ? 0 : Long.parseLong(value);
    }

    @Override
    public long recordFailure(final String key, final Duration window) {
        final String redisKey = KEY_PREFIX + key;
        final Long count = redisTemplate.opsForValue().increment(redisKey);
        final long failures = count == null ? 0 : count;
        if (failures == 1) {
            redisTemplate.expire(redisKey, window);
        }
        return failures;
    }

    @Override
    public Duration timeUntilReset(final String key) {
        final Long seconds = redisTemplate.getExpire(KEY_PREFIX + key, TimeUnit.SECONDS);
        return seconds == null || seconds <= 0 ? Duration.ZERO : Duration.ofSeconds(seconds);
    }

    @Override
    public void reset(final String key) {
        redisTemplate.delete(KEY_PREFIX + key);
    }
}
