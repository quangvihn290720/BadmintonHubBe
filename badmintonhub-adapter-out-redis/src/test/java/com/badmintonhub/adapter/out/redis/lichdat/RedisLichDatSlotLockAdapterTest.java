package com.badmintonhub.adapter.out.redis.lichdat;

import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.TimeRange;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisLichDatSlotLockAdapterTest {

    private static final LoaiSanId COURT_ID = new LoaiSanId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
    private static final TimeRange TIME_RANGE = new TimeRange(
            LocalDateTime.of(2026, 6, 5, 18, 0),
            LocalDateTime.of(2026, 6, 5, 20, 0)
    );
    private static final String EXPECTED_KEY =
            "lichdat:slot:22222222-2222-2222-2222-222222222222:2026-06-05T18:00:2026-06-05T20:00";

    @Test
    void acquireShouldUseSetIfAbsentWithDeterministicKey() {
        final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        final ValueOperations<String, String> operations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(operations);
        when(operations.setIfAbsent(eq(EXPECTED_KEY), eq("locked"), org.mockito.ArgumentMatchers.any())).thenReturn(
                Boolean.TRUE);

        final boolean acquired = new RedisLichDatSlotLockAdapter(redisTemplate).acquire(COURT_ID, TIME_RANGE);

        assertTrue(acquired);
    }

    @Test
    void acquireShouldReturnFalseWhenRedisDoesNotSetKey() {
        final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        final ValueOperations<String, String> operations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(operations);
        when(operations.setIfAbsent(eq(EXPECTED_KEY), eq("locked"), org.mockito.ArgumentMatchers.any())).thenReturn(
                Boolean.FALSE);

        final boolean acquired = new RedisLichDatSlotLockAdapter(redisTemplate).acquire(COURT_ID, TIME_RANGE);

        assertFalse(acquired);
    }

    @Test
    void releaseShouldDeleteDeterministicKey() {
        final StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);

        new RedisLichDatSlotLockAdapter(redisTemplate).release(COURT_ID, TIME_RANGE);

        verify(redisTemplate).delete(EXPECTED_KEY);
    }
}

