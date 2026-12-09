package com.badmintonhub.application.customer.result;

import java.time.Instant;
import java.util.UUID;

public record EmailLogResult(UUID id, String eventType, String recipientMasked, String subject, String status,
                             String provider,
                             String providerMessageId, String errorMessage, Instant createdAt) {
}
