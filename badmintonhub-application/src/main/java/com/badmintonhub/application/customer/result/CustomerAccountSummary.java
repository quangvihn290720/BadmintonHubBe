package com.badmintonhub.application.customer.result;

import java.time.Instant;
import java.util.UUID;

public record CustomerAccountSummary(UUID accountId, UUID khachhangId, String email, String fullName,
                                     boolean emailVerified,
                                     String status, Instant createdAt) {
}
