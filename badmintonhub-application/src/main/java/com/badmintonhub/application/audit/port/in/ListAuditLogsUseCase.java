package com.badmintonhub.application.audit.port.in;

import com.badmintonhub.application.audit.result.AuditLogEntryResult;

import java.util.List;

public interface ListAuditLogsUseCase {

    List<AuditLogEntryResult> listRecent(int limit);
}
