package com.badmintonhub.application.report.service;

import com.badmintonhub.application.report.port.out.RevenueReportRepository;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;
import com.badmintonhub.application.report.result.SignedAmount;
import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.shared.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DailyRevenueReportApplicationServiceTest {

    @Test
    void returnsRepositoryAggregationForDate() {
        final LocalDate date = LocalDate.of(2026, 6, 5);
        final RevenueReportRepository repository = mock(RevenueReportRepository.class);
        final DailyRevenueReportResult expected = new DailyRevenueReportResult(
                date,
                Money.of(BigDecimal.valueOf(200000)),
                Money.of(BigDecimal.valueOf(20000)),
                Money.of(BigDecimal.valueOf(50000)),
                Money.of(BigDecimal.valueOf(170000)),
                Money.of(BigDecimal.valueOf(10000)),
                Money.of(BigDecimal.valueOf(50000)),
                Money.of(BigDecimal.valueOf(210000)),
                1,
                1,
                Money.of(BigDecimal.valueOf(20000)),
                Map.of(PaymentMethod.CASH, SignedAmount.of(BigDecimal.valueOf(210000)))
        );
        when(repository.dailyRevenue(date)).thenReturn(expected);

        final DailyRevenueReportApplicationService service = new DailyRevenueReportApplicationService(repository);

        assertEquals(expected, service.getDailyRevenue(date));
    }

    @Test
    void reportAllowsNegativePaymentMethodBreakdown() {
        final SignedAmount refundHeavyCash = SignedAmount.of(BigDecimal.valueOf(-30000));

        assertEquals(BigDecimal.valueOf(-30000).setScale(2), refundHeavyCash.amount());
    }
}
