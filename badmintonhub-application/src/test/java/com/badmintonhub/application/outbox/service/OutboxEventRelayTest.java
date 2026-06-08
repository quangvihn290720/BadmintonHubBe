package com.badmintonhub.application.outbox.service;

import com.badmintonhub.application.outbox.model.OutboxEvent;
import com.badmintonhub.application.outbox.port.out.OutboxEventPublisher;
import com.badmintonhub.application.outbox.port.out.OutboxEventRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxEventRelayTest {

    private final OutboxEventRepository repository = mock(OutboxEventRepository.class);
    private final OutboxEventPublisher publisher = mock(OutboxEventPublisher.class);
    private final OutboxEventRelay relay = new OutboxEventRelay(repository, publisher);

    @Test
    void publishesPendingEventAndMarksPublished() {
        final OutboxEvent event = event();
        when(repository.findPublishable(10)).thenReturn(List.of(event));

        relay.publishBatch(10);

        verify(publisher).publish(event);
        verify(repository).markPublished(event.id());
    }

    @Test
    void publishFailureMarksFailedNotPublished() {
        final OutboxEvent event = event();
        when(repository.findPublishable(10)).thenReturn(List.of(event));
        org.mockito.Mockito.doThrow(new RuntimeException("kafka down")).when(publisher).publish(event);

        relay.publishBatch(10);

        verify(repository).markFailed(event.id());
        verify(repository, never()).markPublished(event.id());
    }

    @Test
    void emptyBatchDoesNothing() {
        when(repository.findPublishable(10)).thenReturn(List.of());

        relay.publishBatch(10);

        verify(publisher, never()).publish(org.mockito.Mockito.any());
    }

    private static OutboxEvent event() {
        return new OutboxEvent(
                UUID.randomUUID(),
                "LichDat",
                UUID.randomUUID(),
                "LichDatCreated",
                "{\"lichdatId\":\"1\"}",
                "PENDING",
                LocalDateTime.now()
        );
    }
}

