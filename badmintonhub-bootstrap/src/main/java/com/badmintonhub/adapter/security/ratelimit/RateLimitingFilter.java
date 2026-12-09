package com.badmintonhub.adapter.security.ratelimit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Rate limiting theo IP client (lấy từ CF-Connecting-IP do Cloudflare Tunnel gắn, vì backend không mở cổng ra ngoài). -
 * Đăng nhập: chống brute-force. - Đăng ký / gửi lại email xác thực: chống spam API gửi email (Resend). - Toàn bộ API:
 * chống lạm dụng chung.
 */
public class RateLimitingFilter extends OncePerRequestFilter {

    record Rule(String name, String method, String path, int limit, Duration period) {
        boolean matches(final HttpServletRequest request) {
            return (method == null || method.equalsIgnoreCase(request.getMethod()))
                    && (path.endsWith("/**") ? request.getRequestURI().startsWith(path.substring(0, path.length() - 3))
                    : request.getRequestURI().equals(path));
        }
    }

    private final List<Rule> rules;
    private final FixedWindowRateLimiter limiter;

    public RateLimitingFilter(final Clock clock, final int loginPerMinute, final int registerPer15Min,
                              final int resendPer15Min, final int apiPerMinute) {
        this.limiter = new FixedWindowRateLimiter(clock);
        this.rules = List.of(
                new Rule("staff-login", "POST", "/api/v1/auth/login", loginPerMinute, Duration.ofMinutes(1)),
                new Rule("customer-login",
                        "POST",
                        "/api/v1/customer/auth/login",
                        loginPerMinute,
                        Duration.ofMinutes(1)),
                new Rule("refresh", "POST", "/api/v1/auth/refresh", 30, Duration.ofMinutes(1)),
                new Rule("register",
                        "POST",
                        "/api/v1/customer/auth/register",
                        registerPer15Min,
                        Duration.ofMinutes(15)),
                new Rule("resend-email",
                        "POST",
                        "/api/v1/customer/auth/resend-verification",
                        resendPer15Min,
                        Duration.ofMinutes(15)),
                new Rule("verify-email", null, "/api/v1/customer/auth/verify-email", 20, Duration.ofMinutes(15)),
                new Rule("api", null, "/api/**", apiPerMinute, Duration.ofMinutes(1)));
    }

    @Override
    protected boolean shouldNotFilter(final HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod()) || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(final HttpServletRequest request,
                                    final HttpServletResponse response,
                                    final FilterChain chain)
            throws ServletException, IOException {
        final String client = clientIp(request);
        for (final Rule rule : rules) {
            if (!rule.matches(request)) {
                continue;
            }
            final long retryAfter = limiter.tryAcquire(rule.name() + "|" + client, rule.limit(), rule.period());
            if (retryAfter > 0) {
                reject(response, rule, retryAfter);
                return;
            }
            if (!"api".equals(rule.name())) {
                // Endpoint nhạy cảm vẫn tính vào hạn mức chung.
                final long globalRetry =
                        limiter.tryAcquire("api|" + client, rules.getLast().limit(), rules.getLast().period());
                if (globalRetry > 0) {
                    reject(response, rules.getLast(), globalRetry);
                    return;
                }
            }
            break;
        }
        chain.doFilter(request, response);
    }

    static String clientIp(final HttpServletRequest request) {
        final String cf = request.getHeader("CF-Connecting-IP");
        if (cf != null && !cf.isBlank() && cf.length() <= 45) {
            return cf.trim();
        }
        final String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank() && realIp.length() <= 45) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }

    private void reject(final HttpServletResponse response, final Rule rule, final long retryAfterSeconds) throws
            IOException {
        response.setStatus(429);
        response.setHeader("Retry-After", Long.toString(retryAfterSeconds));
        response.setHeader("X-RateLimit-Limit", Integer.toString(rule.limit()));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"success":false,"code":"TOO_MANY_REQUESTS","message":"Rate limit exceeded (%s). Retry after %d seconds","data":null,"timestamp":"%s"}"""
                .formatted(rule.name(), retryAfterSeconds, Instant.now()));
    }
}
