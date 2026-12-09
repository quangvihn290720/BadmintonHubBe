package com.badmintonhub.adapter.out.kafka.outbox;

import com.badmintonhub.application.outbox.model.OutboxEvent;
import com.badmintonhub.application.outbox.port.out.OutboxEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnProperty(prefix = "badmintonhub.kafka", name = "enabled", havingValue = "true", matchIfMissing = true)
class KafkaOutboxEventPublisher implements OutboxEventPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaOutboxEventPublisher.class);
    private static final int SEND_TIMEOUT_SECONDS = 30;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;

    KafkaOutboxEventPublisher(final KafkaTemplate<String, String> kafkaTemplate,
                              @Value("${badmintonhub.kafka.lichdat-events-topic:badmintonhub.lichdat.events}") final String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Override
    public void publish(final OutboxEvent event) {
        final String envelope = """
                {"eventId":"%s","eventType":"%s","aggregateType":"%s","aggregateId":"%s","payload":%s}
                """.formatted(event.id(),
                event.eventType(),
                event.aggregateType(),
                event.aggregateId(),
                event.payload()).trim();
        try {
            kafkaTemplate.send(topic, event.aggregateId().toString(), envelope)
                    .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw publishFailed(event, exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw publishFailed(event, exception);
        }
    }

    private IllegalStateException publishFailed(final OutboxEvent event, final Exception exception) {
        final String message = "Failed to publish outbox event %s (%s) to topic %s: %s"
                .formatted(event.id(), event.eventType(), topic, rootCauseMessage(exception));
        LOGGER.error(message, exception);
        return new IllegalStateException(message, exception);
    }

    private static String rootCauseMessage(final Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getClass().getSimpleName() + ": " + current.getMessage();
    }
}
