package com.badmintonhub.application.outbox.model;

import java.time.LocalDateTime;
import java.util.UUID;

public record OutboxEvent(UUID id, String aggregateType, UUID aggregateId, String eventType, String payload,
                          String status, LocalDateTime createdAt) {
}
