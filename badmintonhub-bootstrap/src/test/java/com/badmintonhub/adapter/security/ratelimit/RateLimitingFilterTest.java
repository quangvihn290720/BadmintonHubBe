package com.badmintonhub.adapter.security.ratelimit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimitingFilterTest {

    private static final int LOGIN_PER_MINUTE = 5;

    private final RateLimitingFilter filter = new RateLimitingFilter(
            Clock.fixed(Instant.parse("2026-12-19T03:00:00Z"), ZoneOffset.UTC), LOGIN_PER_MINUTE, 10, 3, 300);

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/auth/login", "/api/v1/auth/%6cogin", "/%61pi/v1/auth/login"})
    void loginIsLimitedHoweverThePathIsEncoded(final String uri) throws Exception {
        for (int i = 0; i < LOGIN_PER_MINUTE; i++) {
            assertEquals(200, post(uri));
        }
        assertEquals(429, post(uri));
    }

    @Test
    void encodedAndPlainPathsShareOneQuota() throws Exception {
        for (int i = 0; i < LOGIN_PER_MINUTE; i++) {
            assertEquals(200, post("/api/v1/customer/auth/login"));
        }
        assertEquals(429, post("/api/v1/customer/auth/logi%6e"));
    }

    private int post(final String uri) throws Exception {
        final MockHttpServletRequest request = new MockHttpServletRequest("POST", uri);
        final MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response.getStatus();
    }
}
