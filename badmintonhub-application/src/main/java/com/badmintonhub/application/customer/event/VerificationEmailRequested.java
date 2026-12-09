package com.badmintonhub.application.customer.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Sự kiện: cần gửi email xác thực (đăng ký mới hoặc yêu cầu gửi lại).
 */
public record VerificationEmailRequested(UUID accountId, String email, String fullName, String rawToken,
                                         Instant expiresAt) {
}
