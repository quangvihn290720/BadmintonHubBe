package com.badmintonhub.application.outbox.port.out;

import com.badmintonhub.application.outbox.model.OutboxEvent;

public interface OutboxEventPublisher {

    void publish(OutboxEvent event);
}
