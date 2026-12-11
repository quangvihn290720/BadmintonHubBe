package com.badmintonhub.config;

import com.badmintonhub.application.customer.port.in.ExpireOverdueDepositsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Mỗi phút quét đơn online quá hạn cọc và hủy từng đơn trong transaction riêng (một đơn lỗi không chặn các đơn khác).
 */
@Component
@ConditionalOnProperty(prefix = "badmintonhub.customer.deposit-expiry", name = "enabled", havingValue = "true",
        matchIfMissing = true)
class OnlineDepositExpiryScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(OnlineDepositExpiryScheduler.class);

    private final ExpireOverdueDepositsUseCase expireOverdueDepositsUseCase;

    OnlineDepositExpiryScheduler(final ExpireOverdueDepositsUseCase expireOverdueDepositsUseCase) {
        this.expireOverdueDepositsUseCase = expireOverdueDepositsUseCase;
    }

    @Scheduled(initialDelayString = "${badmintonhub.customer.deposit-expiry.initial-delay:30000}",
            fixedDelayString = "${badmintonhub.customer.deposit-expiry.check-interval:60000}")
    void expireOverdueDeposits() {
        for (final UUID lichdatId : expireOverdueDepositsUseCase.findOverdue()) {
            try {
                if (expireOverdueDepositsUseCase.expire(lichdatId)) {
                    LOGGER.info("Cancelled online booking {}: deposit not paid in time", lichdatId);
                }
            } catch (RuntimeException exception) {
                LOGGER.warn("Could not expire online booking {}: {}", lichdatId, exception.getMessage());
            }
        }
    }
}
