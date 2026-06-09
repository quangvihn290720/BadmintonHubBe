package com.badmintonhub.application.audit.port.out;

import com.badmintonhub.application.audit.result.AuditLogEntryResult;

import java.util.List;

public interface AuditLogQueryPort {

    List<AuditLogEntryResult> listRecent(int limit);
}
