package com.badmintonhub.adapter.out.kafka.outbox;

import com.badmintonhub.application.outbox.model.OutboxEvent;
import com.badmintonhub.application.outbox.port.out.OutboxEventPublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "badmintonhub.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
class KafkaOutboxEventPublisher implements OutboxEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;

    KafkaOutboxEventPublisher(
            final KafkaTemplate<String, String> kafkaTemplate,
            @Value("${badmintonhub.kafka.lichdat-events-topic:badmintonhub.lichdat.events}") final String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publish(final OutboxEvent event) {
        kafkaTemplate.send(topic, event.aggregateId().toString(), event.payload()).join();
    }
}

