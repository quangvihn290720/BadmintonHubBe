package com.badmintonhub.adapter.out.redis.auth;

import com.badmintonhub.application.auth.model.StoredRefreshToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RedisRefreshTokenStoreTest {

    private static final UUID NHANVIEN_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final StoredRefreshToken TOKEN = new StoredRefreshToken("abc123", NHANVIEN_ID, "family-1");
    private static final Duration TTL = Duration.ofDays(7);

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> operations;
    private RedisRefreshTokenStore store;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        operations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(operations);
        store = new RedisRefreshTokenStore(redisTemplate);
    }

    @Test
    void saveStoresTokenAndMarksItCurrentInFamily() {
        store.save(TOKEN, TTL);

        verify(operations).set("auth:refresh:token:abc123", NHANVIEN_ID + "|family-1", TTL);
        verify(operations).set("auth:refresh:family:family-1", "abc123", TTL);
    }

    @Test
    void findByHashReadsStoredToken() {
        when(operations.get("auth:refresh:token:abc123")).thenReturn(NHANVIEN_ID + "|family-1");

        assertEquals(Optional.of(TOKEN), store.findByHash("abc123"));
    }

    @Test
    void findByHashIsEmptyForUnknownToken() {
        assertEquals(Optional.empty(), store.findByHash("missing"));
    }

    @Test
    void currentTokenHashReadsFamilyKey() {
        when(operations.get("auth:refresh:family:family-1")).thenReturn("abc123");

        assertEquals(Optional.of("abc123"), store.currentTokenHash("family-1"));
    }

    @Test
    void revokeFamilyDeletesFamilyKey() {
        store.revokeFamily("family-1");

        verify(redisTemplate).delete("auth:refresh:family:family-1");
    }
}
