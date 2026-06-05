package com.badmintonhub.application.audit.port.out;

import java.util.UUID;

public interface AuditLogPort {

    void record(UUID actorId, String action, String entityType, UUID entityId, String newValue);
}
