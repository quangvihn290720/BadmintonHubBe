package com.badmintonhub.application.customer.port.in;

import com.badmintonhub.application.customer.result.CustomerAccountSummary;
import com.badmintonhub.application.customer.result.EmailLogResult;

import java.util.List;
import java.util.UUID;

public interface CustomerAccountAdminUseCase {

    List<CustomerAccountSummary> listAccounts();

    void markEmailVerified(UUID accountId);

    List<EmailLogResult> latestEmailLogs(int limit);
}
