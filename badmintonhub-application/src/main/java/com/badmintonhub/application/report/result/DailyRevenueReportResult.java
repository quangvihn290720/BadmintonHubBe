package com.badmintonhub.application.report.result;

import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.shared.Money;

import java.time.LocalDate;
import java.util.Map;

public record DailyRevenueReportResult(
        LocalDate date,
        Money totalCourtAmount,
        Money totalServiceAmount,
        Money totalDepositAmount,
        Money totalFinalPaymentAmount,
        Money totalRefundAmount,
        Money totalDiscountAmount,
        Money netRevenue,
        long completedBookingCount,
        long cancelledBookingCount,
        Money serviceItemRevenue,
        Map<PaymentMethod, SignedAmount> paymentBreakdownByMethod
) {
}
