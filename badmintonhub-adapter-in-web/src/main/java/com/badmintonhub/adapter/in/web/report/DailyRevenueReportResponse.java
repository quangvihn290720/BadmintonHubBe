package com.badmintonhub.adapter.in.web.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record DailyRevenueReportResponse(
        LocalDate date,
        BigDecimal totalCourtAmount,
        BigDecimal totalServiceAmount,
        BigDecimal totalDepositAmount,
        BigDecimal totalFinalPaymentAmount,
        BigDecimal totalRefundAmount,
        BigDecimal totalDiscountAmount,
        BigDecimal netRevenue,
        long completedBookingCount,
        long cancelledBookingCount,
        BigDecimal serviceItemRevenue,
        Map<String, BigDecimal> paymentBreakdownByMethod
) {
}
