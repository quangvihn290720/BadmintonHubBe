package com.badmintonhub.adapter.in.web.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record DailyRevenueReportResponse(LocalDate date, BigDecimal totalLoaiSanAmount, BigDecimal totalServiceAmount,
                                         BigDecimal totalDepositAmount, BigDecimal totalFinalThanhToanAmount,
                                         BigDecimal totalRefundAmount, BigDecimal totalDiscountAmount,
                                         BigDecimal netRevenue, long completedLichDatCount, long cancelledLichDatCount,
                                         BigDecimal dichVuRevenue, Map<String, BigDecimal> thanhtoanBreakdownByMethod) {
}

