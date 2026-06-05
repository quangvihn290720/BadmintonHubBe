package com.badmintonhub.config;

import com.badmintonhub.application.outbox.port.out.OutboxEventPublisher;
import com.badmintonhub.application.outbox.port.out.OutboxEventRepository;
import com.badmintonhub.application.outbox.service.OutboxEventRelay;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Configuration
@EnableScheduling
class OutboxRelayConfiguration {

    @Bean
    OutboxEventRelay outboxEventRelay(
            final OutboxEventRepository outboxEventRepository,
            final OutboxEventPublisher outboxEventPublisher
    ) {
        return new OutboxEventRelay(outboxEventRepository, outboxEventPublisher);
    }

    @Component
    @ConditionalOnProperty(prefix = "badmintonhub.outbox.relay", name = "enabled", havingValue = "true")
    static class ScheduledOutboxEventRelay {

        private final OutboxEventRelay relay;
        private final int batchSize;

        ScheduledOutboxEventRelay(
                final OutboxEventRelay relay,
                @Value("${badmintonhub.outbox.relay.batch-size:25}") final int batchSize
        ) {
            this.relay = relay;
            this.batchSize = batchSize;
        }

        @Scheduled(fixedDelayString = "${badmintonhub.outbox.relay.fixed-delay:5000}")
        void publishBatch() {
            relay.publishBatch(batchSize);
        }
    }
}
