package com.badmintonhub.adapter.idempotency;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.ResultSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdempotencyFilterTest {

    @Test
    void replaysCompletedResponseForSameRequestHash() throws Exception {
        final NamedParameterJdbcTemplate jdbcTemplate = mock(NamedParameterJdbcTemplate.class);
        final IdempotencyFilter filter = new IdempotencyFilter(jdbcTemplate);
        final MockHttpServletRequest request = request("{}");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final FilterChain chain = mock(FilterChain.class);

        when(jdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class))).thenAnswer(invocation -> {
            final RowMapper<?> mapper = invocation.getArgument(2);
            return List.of(mapper.mapRow(resultSet(hashFor(request, "{}"), 200, "{\"success\":true}", "HOAN_THANH"),
                    0));
        });

        filter.doFilterInternal(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContentAsString()).isEqualTo("{\"success\":true}");
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void rejectsSameKeyWithDifferentRequestHash() throws Exception {
        final NamedParameterJdbcTemplate jdbcTemplate = mock(NamedParameterJdbcTemplate.class);
        final IdempotencyFilter filter = new IdempotencyFilter(jdbcTemplate);
        final MockHttpServletRequest request = request("{\"loaisanId\":\"22222222-2222-2222-2222-222222222222\"}");
        final MockHttpServletResponse response = new MockHttpServletResponse();
        final FilterChain chain = mock(FilterChain.class);

        when(jdbcTemplate.query(anyString(), anyMap(), any(RowMapper.class))).thenAnswer(invocation -> {
            final RowMapper<?> mapper = invocation.getArgument(2);
            return List.of(mapper.mapRow(resultSet("different-hash", 200, "{\"success\":true}", "HOAN_THANH"), 0));
        });

        filter.doFilterInternal(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getContentAsString()).contains("IDEMPOTENCY_CONFLICT");
        verify(chain, never()).doFilter(any(), any());
    }

    private MockHttpServletRequest request(final String body) {
        final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/lichdats");
        request.addHeader("Idempotency-Key", "same-key");
        request.setContent(body.getBytes(StandardCharsets.UTF_8));
        return request;
    }

    private ResultSet resultSet(final String hash, final int statusCode, final String responseBody,
                                final String status) throws Exception {
        final ResultSet resultSet = mock(ResultSet.class);
        when(resultSet.getString("request_hash")).thenReturn(hash);
        when(resultSet.getString("response_body")).thenReturn(responseBody);
        when(resultSet.getInt("status_code")).thenReturn(statusCode);
        when(resultSet.getString("status")).thenReturn(status);
        return resultSet;
    }

    private String hashFor(final MockHttpServletRequest request, final String body) throws Exception {
        final String input = request.getMethod() + "|" + request.getRequestURI() + "||" + body;
        final MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return String.format("%064x", new BigInteger(1, digest.digest(input.getBytes(StandardCharsets.UTF_8))));
    }
}


