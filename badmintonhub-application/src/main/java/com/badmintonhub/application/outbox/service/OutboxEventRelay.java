package com.badmintonhub.application.outbox.service;

import com.badmintonhub.application.outbox.model.OutboxEvent;
import com.badmintonhub.application.outbox.port.out.OutboxEventPublisher;
import com.badmintonhub.application.outbox.port.out.OutboxEventRepository;

public class OutboxEventRelay {

    private final OutboxEventRepository repository;
    private final OutboxEventPublisher publisher;

    public OutboxEventRelay(final OutboxEventRepository repository, final OutboxEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public void publishBatch(final int batchSize) {
        for (final OutboxEvent event : repository.findPublishable(batchSize)) {
            try {
                publisher.publish(event);
                repository.markPublished(event.id());
            } catch (RuntimeException exception) {
                repository.markFailed(event.id());
            }
        }
    }
}
