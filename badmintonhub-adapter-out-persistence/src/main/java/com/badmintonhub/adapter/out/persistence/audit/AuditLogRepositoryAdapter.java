package com.badmintonhub.adapter.out.persistence.audit;

import com.badmintonhub.application.audit.port.out.AuditLogPort;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

@Repository
class AuditLogRepositoryAdapter implements AuditLogPort {

    private final AuditLogJpaRepository repository;

    AuditLogRepositoryAdapter(final AuditLogJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void record(final UUID actorId,
                       final String action,
                       final String entityType,
                       final UUID entityId,
                       final String newValue) {
        final AuditLogJpaEntity entity = new AuditLogJpaEntity();
        entity.setId(UUID.randomUUID());
        entity.setActorId(actorId);
        entity.setAction(action);
        entity.setEntityType(entityType);
        entity.setEntityId(entityId);
        entity.setNewValue(newValue);
        entity.setCreatedAt(LocalDateTime.now());
        repository.save(entity);
    }
}
