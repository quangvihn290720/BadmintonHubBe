package com.badmintonhub.application.audit.result;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuditLogEntryResult(UUID id, UUID actorId, String action, String entityType, UUID entityId,
                                  String newValue, LocalDateTime createdAt) {
}
