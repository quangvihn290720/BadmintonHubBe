package com.badmintonhub.application.customer.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationTokenRepository {

    void save(UUID accountId, String tokenHash, Instant expiresAt);

    /**
     * Đánh dấu đã dùng một cách nguyên tử; trả về accountId nếu token hợp lệ, chưa dùng và chưa hết hạn.
     */
    Optional<UUID> consume(String tokenHash, Instant now);

    void invalidateAll(UUID accountId, Instant now);
}
