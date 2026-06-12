package com.badmintonhub.adapter.out.redis.notification;

import com.badmintonhub.application.notification.port.out.NotificationDedupPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedisNotificationDedupAdapter implements NotificationDedupPort {

    private static final String KEY_PREFIX = "notification:dedup:";
    private static final Duration TTL = Duration.ofDays(7);

    private final StringRedisTemplate redisTemplate;

    public RedisNotificationDedupAdapter(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean tryAcquire(final String dedupKey) {
        final Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(KEY_PREFIX + dedupKey, "1", TTL);
        return Boolean.TRUE.equals(acquired);
    }
}
