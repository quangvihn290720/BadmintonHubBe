package com.badmintonhub.application.report.result;

import com.badmintonhub.domain.thanhtoan.PhuongThuc;
import com.badmintonhub.domain.shared.Money;

import java.time.LocalDate;
import java.util.Map;

public record DailyRevenueReportResult(
        LocalDate date,
        Money totalLoaiSanAmount,
        Money totalServiceAmount,
        Money totalDepositAmount,
        Money totalFinalThanhToanAmount,
        Money totalRefundAmount,
        Money totalDiscountAmount,
        Money netRevenue,
        long completedLichDatCount,
        long cancelledLichDatCount,
        Money dichVuRevenue,
        Map<PhuongThuc, SignedAmount> thanhtoanBreakdownByMethod
) {
}


