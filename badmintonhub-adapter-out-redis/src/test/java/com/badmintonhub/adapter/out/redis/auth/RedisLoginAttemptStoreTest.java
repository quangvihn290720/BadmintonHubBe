package com.badmintonhub.adapter.out.redis.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisLoginAttemptStoreTest {

    private static final String REDIS_KEY = "auth:login:failures:username:admin";
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> operations;
    private RedisLoginAttemptStore store;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        operations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(operations);
        store = new RedisLoginAttemptStore(redisTemplate);
    }

    @Test
    void firstFailureStartsTheWindow() {
        when(operations.increment(REDIS_KEY)).thenReturn(1L);

        final long count = store.recordFailure("username:admin", WINDOW);

        assertEquals(1, count);
        verify(redisTemplate).expire(REDIS_KEY, WINDOW);
    }

    @Test
    void laterFailuresDoNotExtendTheWindow() {
        when(operations.increment(REDIS_KEY)).thenReturn(3L);

        final long count = store.recordFailure("username:admin", WINDOW);

        assertEquals(3, count);
        verify(redisTemplate, never()).expire(anyString(), any(Duration.class));
    }

    @Test
    void failureCountReadsStoredCounter() {
        when(operations.get(REDIS_KEY)).thenReturn("4");

        assertEquals(4, store.failureCount("username:admin"));
    }

    @Test
    void failureCountIsZeroWhenKeyIsMissing() {
        when(operations.get(REDIS_KEY)).thenReturn(null);

        assertEquals(0, store.failureCount("username:admin"));
    }

    @Test
    void timeUntilResetUsesKeyTtl() {
        when(redisTemplate.getExpire(REDIS_KEY, TimeUnit.SECONDS)).thenReturn(600L);

        assertEquals(Duration.ofSeconds(600), store.timeUntilReset("username:admin"));
    }

    @Test
    void timeUntilResetIsZeroWhenKeyIsMissing() {
        // Redis answers -2 for a missing key and -1 for a key without TTL.
        when(redisTemplate.getExpire(REDIS_KEY, TimeUnit.SECONDS)).thenReturn(-2L);

        assertEquals(Duration.ZERO, store.timeUntilReset("username:admin"));
    }

    @Test
    void resetDeletesKey() {
        store.reset("username:admin");

        verify(redisTemplate).delete(REDIS_KEY);
    }
}
