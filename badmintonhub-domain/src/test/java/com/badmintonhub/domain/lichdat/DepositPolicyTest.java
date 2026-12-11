package com.badmintonhub.domain.lichdat;

import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DepositPolicyTest {

    private final DepositPolicy policy = DepositPolicy.standard();

    @Test
    void minimumIsThirtyPercentRoundedToTheDong() {
        assertEquals(0, BigDecimal.valueOf(27000).compareTo(policy.minimumFor(money(90000)).amount()));
        assertEquals(0, BigDecimal.valueOf(40500).compareTo(policy.minimumFor(money(135000)).amount()));
        assertEquals(0, BigDecimal.valueOf(33333).compareTo(policy.minimumFor(money(111111)).amount()));
        assertEquals(0, BigDecimal.ZERO.compareTo(policy.minimumFor(Money.zero()).amount()));
    }

    @Test
    void depositBelowTheMinimumIsRejected() {
        assertThrows(BusinessException.class, () -> policy.ensureSatisfiedBy(money(26999), money(90000)));
        assertThrows(BusinessException.class, () -> policy.ensureSatisfiedBy(Money.zero(), money(90000)));
        assertThrows(BusinessException.class, () -> policy.ensureSatisfiedBy(null, money(90000)));
    }

    @Test
    void depositAtOrAboveTheMinimumIsAccepted() {
        assertDoesNotThrow(() -> policy.ensureSatisfiedBy(money(27000), money(90000)));
        assertDoesNotThrow(() -> policy.ensureSatisfiedBy(money(90000), money(90000)));
    }

    @Test
    void percentMustBeBetweenZeroAndOneHundred() {
        assertThrows(IllegalArgumentException.class, () -> new DepositPolicy(-1));
        assertThrows(IllegalArgumentException.class, () -> new DepositPolicy(101));
        assertEquals(0, BigDecimal.valueOf(90000).compareTo(new DepositPolicy(100).minimumFor(money(90000)).amount()));
    }

    private static Money money(final long value) {
        return Money.of(BigDecimal.valueOf(value));
    }
}
