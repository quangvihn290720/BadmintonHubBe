package com.badmintonhub.application.report.result;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record SignedAmount(BigDecimal amount) {

    public SignedAmount {
        amount = Objects.requireNonNull(amount).setScale(2, RoundingMode.HALF_UP);
    }

    public static SignedAmount of(final BigDecimal amount) {
        return new SignedAmount(amount);
    }
}
