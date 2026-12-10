package com.badmintonhub.adapter.in.web.shared;

import jakarta.servlet.http.HttpServletRequest;

/**
 * IP thật của client. Trên VPS, nginx ghi đè {@code CF-Connecting-IP} và {@code X-Real-IP} bằng IP do Cloudflare báo,
 * nên client không giả được. Backend không mở cổng ra Internet; nếu chạy trực tiếp (dev) thì các header này giả được.
 * Dùng chung cho rate limit và khóa đăng nhập để hai nơi luôn nhìn thấy cùng một IP.
 */
public final class ClientIp {

    private static final int MAX_IP_LENGTH = 45;

    private ClientIp() {
    }

    public static String of(final HttpServletRequest request) {
        final String cloudflare = header(request, "CF-Connecting-IP");
        if (cloudflare != null) {
            return cloudflare;
        }
        final String realIp = header(request, "X-Real-IP");
        return realIp != null ? realIp : request.getRemoteAddr();
    }

    private static String header(final HttpServletRequest request, final String name) {
        final String value = request.getHeader(name);
        return value == null || value.isBlank() || value.length() > MAX_IP_LENGTH ? null : value.trim();
    }
}
