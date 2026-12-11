package com.badmintonhub.application.lichdat.result;

import java.math.BigDecimal;

public record DepositQuoteResult(BigDecimal estimatedAmount, int depositPercent, BigDecimal minimumDeposit) {
}
