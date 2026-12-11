package com.badmintonhub.domain.lichdat;

import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Quy tắc tiền cọc: tối thiểu một tỉ lệ phần trăm của tiền sân dự tính (làm tròn tới đồng). Áp dụng cho cả đặt tại quầy
 * lẫn đặt online, và được kiểm tra ở backend (không tin số tiền client gửi lên).
 */
public record DepositPolicy(int percent) {

    public DepositPolicy {
        if (percent < 0 || percent > 100) {
            throw new IllegalArgumentException("Deposit percent must be between 0 and 100");
        }
    }

    public static DepositPolicy standard() {
        return new DepositPolicy(30);
    }

    public Money minimumFor(final Money estimatedAmount) {
        Objects.requireNonNull(estimatedAmount);
        return Money.of(estimatedAmount.amount()
                .multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP));
    }

    public void ensureSatisfiedBy(final Money deposit, final Money estimatedAmount) {
        final Money minimum = minimumFor(estimatedAmount);
        if (deposit == null || deposit.amount().compareTo(minimum.amount()) < 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "Deposit must be at least %s VND (%d%% of the estimated court fee %s VND)".formatted(
                            minimum.amount().setScale(0, RoundingMode.HALF_UP).toPlainString(),
                            percent,
                            estimatedAmount.amount().setScale(0, RoundingMode.HALF_UP).toPlainString()));
        }
    }
}
