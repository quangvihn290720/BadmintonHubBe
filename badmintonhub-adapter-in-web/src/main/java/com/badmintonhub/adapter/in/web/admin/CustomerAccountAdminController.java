package com.badmintonhub.adapter.in.web.admin;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.customer.port.in.CustomerAccountAdminUseCase;
import com.badmintonhub.application.customer.result.CustomerAccountSummary;
import com.badmintonhub.application.customer.result.EmailLogResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Chỉ ADMIN (cấu hình trong SecurityConfig).
 */
@RestController
@RequestMapping("/api/v1/admin")
public class CustomerAccountAdminController {

    private final CustomerAccountAdminUseCase useCase;

    public CustomerAccountAdminController(final CustomerAccountAdminUseCase useCase) {
        this.useCase = useCase;
    }

    @GetMapping("/customer-accounts")
    public ApiResponse<List<CustomerAccountSummary>> listAccounts() {
        return ApiResponse.success(useCase.listAccounts());
    }

    /**
     * Xác thực thủ công tại quầy (khách không nhận được email).
     */
    @PostMapping("/customer-accounts/{accountId}/verify-email")
    public ApiResponse<String> verify(@PathVariable final UUID accountId) {
        useCase.markEmailVerified(accountId);
        return ApiResponse.success("verified");
    }

    @GetMapping("/email-logs")
    public ApiResponse<List<EmailLogResult>> emailLogs(@RequestParam(name = "limit", defaultValue = "50") final int limit) {
        return ApiResponse.success(useCase.latestEmailLogs(limit));
    }
}
