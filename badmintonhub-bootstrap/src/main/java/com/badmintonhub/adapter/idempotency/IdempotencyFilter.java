package com.badmintonhub.adapter.idempotency;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
class IdempotencyFilter extends OncePerRequestFilter {

    private static final String HEADER = "Idempotency-Key";
    private static final String DANG_XU_LY = "DANG_XU_LY";
    private static final String HOAN_THANH = "HOAN_THANH";
    private static final String THAT_BAI = "THAT_BAI";

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    IdempotencyFilter(final NamedParameterJdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;

        this.objectMapper = new ObjectMapper();

        this.objectMapper.findAndRegisterModules();

    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request,
                                    final HttpServletResponse response,
                                    final FilterChain filterChain) throws ServletException, IOException {
        final String key = request.getHeader(HEADER);
        if (key == null || key.isBlank() || !isCriticalWrite(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        final CachedBodyHttpServletRequest cachedRequest = new CachedBodyHttpServletRequest(request);
        final String hash = requestHash(cachedRequest);
        final Optional<StoredResponse> stored = findStored(key);
        if (stored.isPresent()) {
            replayOrReject(stored.get(), hash, response);
            return;
        }

        if (!insertProcessing(key, hash)) {
            findStored(key).ifPresentOrElse(storedResponse -> replayOrReject(storedResponse, hash, response),
                    () -> writeConflict(response, "Idempotency key is being processed"));
            return;
        }

        final CachedBodyHttpServletResponse cachedResponse = new CachedBodyHttpServletResponse(response);
        try {
            filterChain.doFilter(cachedRequest, cachedResponse);
            final byte[] responseBody = cachedResponse.body();
            storeCompleted(key, responseBody, cachedResponse.getStatus());
            cachedResponse.copyBodyToResponse();
        } catch (Exception exception) {
            storeFailed(key);
            throw exception;
        }
    }

    private boolean isCriticalWrite(final HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return false;
        }
        final String path = request.getRequestURI();
        return path.equals("/api/v1/lichdats") || path.matches(
                "/api/v1/lichdats/[^/]+/(check-in|service-items|check-out|khuyenmai|cancel)");
    }

    private String requestHash(final CachedBodyHttpServletRequest request) {
        final String input =
                request.getMethod() + "|" + request.getRequestURI() + "|" + (request.getQueryString() == null
                        ? ""
                        : request.getQueryString()) + "|" + new String(request.body(), StandardCharsets.UTF_8);
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return String.format("%064x", new BigInteger(1, digest.digest(input.getBytes(StandardCharsets.UTF_8))));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash request", exception);
        }
    }

    private Optional<StoredResponse> findStored(final String key) {
        return jdbcTemplate.query("""
                        select request_hash, response_body, status_code, status
                        from idempotency_keys
                        where request_key = :key
                          and expired_at > current_timestamp
                        """,
                Map.of("key", key),
                (rs, rowNum) -> new StoredResponse(rs.getString("request_hash"),
                        rs.getString("response_body"),
                        rs.getInt("status_code"),
                        rs.getString("status"))).stream().findFirst();
    }

    private boolean insertProcessing(final String key, final String hash) {
        try {
            return jdbcTemplate.update("""
                            insert into idempotency_keys
                                (id, request_key, request_hash, status, created_at, expired_at)
                            values
                                (:id, :key, :hash, :status, current_timestamp, :expiredAt)
                            """,
                    Map.of("id",
                            UUID.randomUUID(),
                            "key",
                            key,
                            "hash",
                            hash,
                            "status",
                            DANG_XU_LY,
                            "expiredAt",
                            LocalDateTime.now().plusHours(24))) == 1;
        } catch (DataIntegrityViolationException exception) {
            return false;
        }
    }


    private void storeCompleted(final String key, final byte[] body, final int statusCode) {
        jdbcTemplate.update("""
                        update idempotency_keys
                        set response_body = :body,
                            status_code = :statusCode,
                            status = :status
                        where request_key = :key
                        """,
                Map.of("body",
                        new String(body, StandardCharsets.UTF_8),
                        "statusCode",
                        statusCode,
                        "status",
                        HOAN_THANH,
                        "key",
                        key));
    }

    private void storeFailed(final String key) {
        jdbcTemplate.update("""
                update idempotency_keys
                set status = :status
                where request_key = :key
                """, Map.of("status", THAT_BAI, "key", key));

    }

    private void replayOrReject(final StoredResponse stored, final String hash, final HttpServletResponse response) {
        try {
            if (!stored.requestHash().equals(hash)) {
                writeConflict(response, "Idempotency key was used with a different request");
                return;
            }
            if (!HOAN_THANH.equals(stored.status())) {
                writeConflict(response, "Idempotency key is being processed");
                return;
            }
            response.setStatus(stored.statusCode());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(stored.responseBody());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to replay idempotent response", exception);
        }
    }

    private void writeConflict(final HttpServletResponse response, final String message) {
        try {
            response.setStatus(HttpServletResponse.SC_CONFLICT);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter()
                    .write(objectMapper.writeValueAsString(ApiResponse.failure("IDEMPOTENCY_CONFLICT", message)));
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to write idempotency conflict", exception);
        }
    }

    private record StoredResponse(String requestHash, String responseBody, int statusCode, String status) {
    }
}


