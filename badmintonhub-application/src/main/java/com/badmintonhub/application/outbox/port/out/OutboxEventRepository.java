package com.badmintonhub.application.outbox.port.out;

import com.badmintonhub.application.outbox.model.OutboxEvent;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository {

    List<OutboxEvent> findPublishable(int limit);

    void markPublished(UUID eventId);

    void markFailed(UUID eventId);
}
