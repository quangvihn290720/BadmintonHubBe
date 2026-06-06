package com.badmintonhub.config;

import com.badmintonhub.application.booking.port.out.BookingSlotLockPort;
import com.badmintonhub.application.outbox.model.OutboxEvent;
import com.badmintonhub.application.outbox.port.out.OutboxEventPublisher;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.shared.TimeRange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class FreeTierAdapterConfiguration {

    @Bean
    @ConditionalOnMissingBean
    BookingSlotLockPort noOpBookingSlotLockPort() {
        return new BookingSlotLockPort() {
            @Override
            public boolean acquire(final CourtId courtId, final TimeRange timeRange) {
                return true;
            }

            @Override
            public void release(final CourtId courtId, final TimeRange timeRange) {
                // PostgreSQL overlap constraints remain the source of truth in free deployments.
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean
    OutboxEventPublisher noOpOutboxEventPublisher() {
        return new OutboxEventPublisher() {
            @Override
            public void publish(final OutboxEvent event) {
                // Outbox rows are still persisted; the relay is disabled in prod-free.
            }
        };
    }
}
