package com.badmintonhub.adapter.out.redis.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisAccessTokenBlacklistTest {

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> operations;
    private RedisAccessTokenBlacklist blacklist;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        operations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(operations);
        blacklist = new RedisAccessTokenBlacklist(redisTemplate);
    }

    @Test
    void revokeStoresTokenIdUntilTokenWouldExpire() {
        blacklist.revoke("jti-1", Duration.ofMinutes(10));

        verify(operations).set("auth:access:revoked:jti-1", "1", Duration.ofMinutes(10));
    }

    @Test
    void isRevokedChecksKeyExists() {
        when(redisTemplate.hasKey("auth:access:revoked:jti-1")).thenReturn(true);

        assertTrue(blacklist.isRevoked("jti-1"));
        assertFalse(blacklist.isRevoked("jti-2"));
    }
}
