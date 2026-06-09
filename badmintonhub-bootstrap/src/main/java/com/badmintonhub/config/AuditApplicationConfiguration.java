package com.badmintonhub.config;

import com.badmintonhub.application.audit.port.in.ListAuditLogsUseCase;
import com.badmintonhub.application.audit.service.AuditLogQueryApplicationService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

@Configuration
class AuditApplicationConfiguration {

    @Bean
    AuditLogQueryApplicationService auditLogQueryApplicationService(final com.badmintonhub.application.audit.port.out.AuditLogQueryPort auditLogQueryPort) {
        return new AuditLogQueryApplicationService(auditLogQueryPort);
    }

    @Bean
    @Primary
    ListAuditLogsUseCase listAuditLogsUseCase(final AuditLogQueryApplicationService service) {
        return new TransactionalListAuditLogsUseCase(service);
    }

    public static class TransactionalListAuditLogsUseCase implements ListAuditLogsUseCase {

        private final ListAuditLogsUseCase delegate;

        TransactionalListAuditLogsUseCase(final ListAuditLogsUseCase delegate) {
            this.delegate = delegate;
        }

        @Override
        @Transactional(readOnly = true)
        public java.util.List<com.badmintonhub.application.audit.result.AuditLogEntryResult> listRecent(final int limit) {
            return delegate.listRecent(limit);
        }
    }
}
