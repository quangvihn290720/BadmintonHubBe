package com.badmintonhub.domain.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record Money(BigDecimal amount) {

    public Money {
        if (amount == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Amount must not be null");
        }

        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Amount must not be negative");
        }

        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static Money zero() {
        return new Money(BigDecimal.ZERO);
    }

    public static Money of(final BigDecimal amount) {
        return new Money(amount);
    }

    public Money add(final Money other) {
        return new Money(amount.add(other.amount));
    }

    public Money subtract(final Money other) {
        final BigDecimal result = amount.subtract(other.amount);

        if (result.compareTo(BigDecimal.ZERO) < 0) {
            return Money.zero();
        }

        return new Money(result);
    }

    public Money multiply(final BigDecimal multiplier) {
        if (multiplier == null || multiplier.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Multiplier must not be negative");
        }

        return new Money(amount.multiply(multiplier));
    }
}
