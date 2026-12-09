package com.badmintonhub.adapter.events;

import com.badmintonhub.application.shared.DomainEventPublisher;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Adapter của Observer pattern: chuyển sự kiện nghiệp vụ sang Spring ApplicationEvent.
 */
@Component
class SpringDomainEventPublisher implements DomainEventPublisher {

    private final ApplicationEventPublisher publisher;

    SpringDomainEventPublisher(final ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(final Object event) {
        publisher.publishEvent(event);
    }
}
