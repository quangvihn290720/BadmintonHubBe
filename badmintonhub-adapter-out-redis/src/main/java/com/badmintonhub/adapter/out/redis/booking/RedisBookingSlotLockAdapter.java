package com.badmintonhub.adapter.out.redis.booking;

import com.badmintonhub.application.booking.port.out.BookingSlotLockPort;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.shared.TimeRange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConditionalOnProperty(prefix = "badmintonhub.redis", name = "enabled", havingValue = "true", matchIfMissing = true)
class RedisBookingSlotLockAdapter implements BookingSlotLockPort {

    private static final Duration LOCK_TTL = Duration.ofMinutes(3);
    private static final String LOCK_VALUE = "locked";

    private final StringRedisTemplate redisTemplate;

    RedisBookingSlotLockAdapter(final StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean acquire(final CourtId courtId, final TimeRange timeRange) {
        return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(key(courtId, timeRange), LOCK_VALUE, LOCK_TTL));
    }

    @Override
    public void release(final CourtId courtId, final TimeRange timeRange) {
        redisTemplate.delete(key(courtId, timeRange));
    }

    private String key(final CourtId courtId, final TimeRange timeRange) {
        return "booking:slot:%s:%s:%s".formatted(courtId.value(), timeRange.startTime(), timeRange.endTime());
    }
}
