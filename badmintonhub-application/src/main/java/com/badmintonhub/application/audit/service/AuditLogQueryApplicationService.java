package com.badmintonhub.application.audit.service;

import com.badmintonhub.application.audit.port.in.ListAuditLogsUseCase;
import com.badmintonhub.application.audit.port.out.AuditLogQueryPort;
import com.badmintonhub.application.audit.result.AuditLogEntryResult;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.util.List;
import java.util.Objects;

public class AuditLogQueryApplicationService implements ListAuditLogsUseCase {

    private static final int DEFAULT_LIMIT = 50;
    private static final int MAX_LIMIT = 200;

    private final AuditLogQueryPort auditLogQueryPort;

    public AuditLogQueryApplicationService(final AuditLogQueryPort auditLogQueryPort) {
        this.auditLogQueryPort = Objects.requireNonNull(auditLogQueryPort);
    }

    @Override
    public List<AuditLogEntryResult> listRecent(final int limit) {
        return auditLogQueryPort.listRecent(normalizeLimit(limit));
    }

    private int normalizeLimit(final int limit) {
        if (limit <= 0) {
            return DEFAULT_LIMIT;
        }
        if (limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Audit log limit must be at most 200");
        }
        return limit;
    }
}
