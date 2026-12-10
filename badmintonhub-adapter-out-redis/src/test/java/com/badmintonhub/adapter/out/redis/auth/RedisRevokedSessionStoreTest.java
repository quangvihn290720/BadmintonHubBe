package com.badmintonhub.adapter.out.redis.auth;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings("unchecked")
class RedisRevokedSessionStoreTest {

    private static final UUID SESSION = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String KEY = "auth:session:revoked:11111111-1111-1111-1111-111111111111";

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final RedisRevokedSessionStore store = new RedisRevokedSessionStore(redis);

    RedisRevokedSessionStoreTest() {
        when(redis.opsForValue()).thenReturn(values);
    }

    @Test
    void revokeStoresKeyThatExpiresWithTheAccessToken() {
        store.revoke(SESSION, Duration.ofMinutes(15));

        verify(values).set(KEY, "1", Duration.ofMinutes(15));
    }

    @Test
    void sessionIsRevokedWhileItsKeyExists() {
        when(redis.hasKey(KEY)).thenReturn(Boolean.TRUE);

        assertTrue(store.isRevoked(SESSION));
    }

    @Test
    void sessionWithoutKeyIsNotRevoked() {
        when(redis.hasKey(KEY)).thenReturn(Boolean.FALSE);

        assertFalse(store.isRevoked(SESSION));
    }

    @Test
    void redisOutageDoesNotBreakLogoutOrEveryAuthenticatedRequest() {
        doThrow(new RedisConnectionFailureException("down")).when(values).set(anyString(), anyString(),
                any(Duration.class));
        when(redis.hasKey(eq(KEY))).thenThrow(new RedisConnectionFailureException("down"));

        assertDoesNotThrow(() -> store.revoke(SESSION, Duration.ofMinutes(15)));
        assertFalse(store.isRevoked(SESSION));
    }
}
