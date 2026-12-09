package com.badmintonhub.adapter.out.redis.lichdat;

import com.badmintonhub.application.lichdat.port.out.LichDatSlotLockPort;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.TimeRange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true", matchIfMissing = true)
class RedisLichDatSlotLockAdapter implements LichDatSlotLockPort {

    private static final Duration LOCK_TTL = Duration.ofMinutes(3);
    private static final String LOCK_VALUE = "locked";

    private final StringRedisTemplate redisTemplate;

    RedisLichDatSlotLockAdapter(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean acquire(final LoaiSanId loaisanId, final TimeRange timeRange) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue()
                .setIfAbsent(key(loaisanId, timeRange), LOCK_VALUE, LOCK_TTL));
    }

    @Override
    public void release(final LoaiSanId loaisanId, final TimeRange timeRange) {
        redisTemplate.delete(key(loaisanId, timeRange));
    }

    private String key(final LoaiSanId loaisanId, final TimeRange timeRange) {
        return "lichdat:slot:%s:%s:%s".formatted(loaisanId.value(), timeRange.startTime(), timeRange.endTime());
    }
}

