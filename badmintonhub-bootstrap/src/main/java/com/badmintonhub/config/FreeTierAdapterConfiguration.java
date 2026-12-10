package com.badmintonhub.config;

import com.badmintonhub.adapter.security.session.InMemoryRevokedSessionStore;
import com.badmintonhub.application.auth.port.out.RevokedSessionStore;
import com.badmintonhub.application.lichdat.port.out.LichDatSlotLockPort;
import com.badmintonhub.application.notification.port.out.NotificationDedupPort;
import com.badmintonhub.application.notification.port.out.NotificationPort;
import com.badmintonhub.application.outbox.model.OutboxEvent;
import com.badmintonhub.application.outbox.port.out.OutboxEventPublisher;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.TimeRange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class FreeTierAdapterConfiguration {

    @Bean
    @ConditionalOnMissingBean
    LichDatSlotLockPort noOpLichDatSlotLockPort() {
        return new LichDatSlotLockPort() {
            @Override
            public boolean acquire(final LoaiSanId loaisanId, final TimeRange timeRange) {
                return true;
            }

            @Override
            public void release(final LoaiSanId loaisanId, final TimeRange timeRange) {
                // PostgreSQL overlap constraints remain the source of truth in free deployments.
            }
        };
    }

    @Bean
    @ConditionalOnMissingBean
    RevokedSessionStore inMemoryRevokedSessionStore(final Clock clock) {
        return new InMemoryRevokedSessionStore(clock);
    }

    @Bean
    @ConditionalOnMissingBean
    NotificationDedupPort noOpNotificationDedupPort() {
        return dedupKey -> true;
    }

    @Bean
    @ConditionalOnMissingBean
    NotificationPort noOpNotificationPort() {
        return command -> {
            // Notifications are optional in local/free deployments.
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

