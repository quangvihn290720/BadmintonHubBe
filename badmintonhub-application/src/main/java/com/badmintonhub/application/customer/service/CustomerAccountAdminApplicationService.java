package com.badmintonhub.application.customer.service;

import com.badmintonhub.application.customer.port.in.CustomerAccountAdminUseCase;
import com.badmintonhub.application.customer.port.out.CustomerAccountRepository;
import com.badmintonhub.application.customer.port.out.EmailLogPort;
import com.badmintonhub.application.customer.result.CustomerAccountSummary;
import com.badmintonhub.application.customer.result.EmailLogResult;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.taikhoan.CustomerAccount;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class CustomerAccountAdminApplicationService implements CustomerAccountAdminUseCase {

    private final CustomerAccountRepository accounts;
    private final EmailLogPort emailLogs;
    private final Clock clock;

    public CustomerAccountAdminApplicationService(final CustomerAccountRepository accounts,
                                                  final EmailLogPort emailLogs,
                                                  final Clock clock) {
        this.accounts = Objects.requireNonNull(accounts);
        this.emailLogs = Objects.requireNonNull(emailLogs);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public List<CustomerAccountSummary> listAccounts() {
        return accounts.listAccounts();
    }

    @Override
    public void markEmailVerified(final UUID accountId) {
        final CustomerAccount account = accounts.findById(accountId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Customer account not found"));
        account.verifyEmail(clock.instant());
        accounts.markEmailVerified(account);
    }

    @Override
    public List<EmailLogResult> latestEmailLogs(final int limit) {
        return emailLogs.latest(Math.max(1, Math.min(limit, 200)));
    }
}
