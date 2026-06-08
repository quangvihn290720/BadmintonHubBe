package com.badmintonhub.adapter.out.persistence.lichdat;

import com.badmintonhub.application.outbox.model.OutboxEvent;
import com.badmintonhub.application.outbox.port.out.OutboxEventRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
class OutboxEventRepositoryAdapter implements OutboxEventRepository {

    private static final String PENDING = "PENDING";
    private static final String FAILED = "FAILED";
    private static final String PUBLISHED = "PUBLISHED";

    private final OutboxEventJpaRepository repository;

    OutboxEventRepositoryAdapter(final OutboxEventJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<OutboxEvent> findPublishable(final int limit) {
        return repository.findByStatusInOrderByCreatedAtAsc(List.of(PENDING, FAILED), PageRequest.of(0, limit)).stream()
                .map(this::toOutboxEvent)
                .toList();
    }

    @Override
    public void markPublished(final UUID eventId) {
        repository.findById(eventId).ifPresent(event -> {
            event.setStatus(PUBLISHED);
            event.setPublishedAt(LocalDateTime.now());
            repository.save(event);
        });
    }

    @Override
    public void markFailed(final UUID eventId) {
        repository.findById(eventId).ifPresent(event -> {
            event.setStatus(FAILED);
            repository.save(event);
        });
    }

    private OutboxEvent toOutboxEvent(final OutboxEventJpaEntity entity) {
        return new OutboxEvent(
                entity.getId(),
                entity.getAggregateType(),
                entity.getAggregateId(),
                entity.getEventType(),
                entity.getPayload(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }
}

