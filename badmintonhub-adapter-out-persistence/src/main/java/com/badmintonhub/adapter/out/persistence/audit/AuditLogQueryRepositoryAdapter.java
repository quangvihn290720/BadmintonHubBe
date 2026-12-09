package com.badmintonhub.adapter.out.persistence.audit;

import com.badmintonhub.application.audit.port.out.AuditLogQueryPort;
import com.badmintonhub.application.audit.result.AuditLogEntryResult;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
class AuditLogQueryRepositoryAdapter implements AuditLogQueryPort {

    private final AuditLogJpaRepository repository;

    AuditLogQueryRepositoryAdapter(final AuditLogJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<AuditLogEntryResult> listRecent(final int limit) {
        return repository.findRecent(PageRequest.of(0, limit))
                .stream()
                .map(entity -> new AuditLogEntryResult(entity.getId(),
                        entity.getActorId(),
                        entity.getAction(),
                        entity.getEntityType(),
                        entity.getEntityId(),
                        entity.getNewValue(),
                        entity.getCreatedAt()))
                .toList();
    }
}
