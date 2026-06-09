package com.badmintonhub.adapter.in.web.admin;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.audit.port.in.ListAuditLogsUseCase;
import com.badmintonhub.application.audit.result.AuditLogEntryResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/audit-logs")
public class AuditLogController {

    private final ListAuditLogsUseCase listAuditLogsUseCase;

    public AuditLogController(final ListAuditLogsUseCase listAuditLogsUseCase) {
        this.listAuditLogsUseCase = listAuditLogsUseCase;
    }

    @GetMapping
    public ApiResponse<List<AuditLogEntryResult>> listAuditLogs(
            @RequestParam(defaultValue = "50") final int limit) {
        return ApiResponse.success(listAuditLogsUseCase.listRecent(limit));
    }
}
