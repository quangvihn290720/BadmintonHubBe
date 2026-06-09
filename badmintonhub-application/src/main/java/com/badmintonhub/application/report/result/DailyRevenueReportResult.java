package com.badmintonhub.application.report.result;

import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.thanhtoan.PhuongThuc;

import java.time.LocalDate;
import java.util.Map;

public record DailyRevenueReportResult(LocalDate date, Money totalLoaiSanAmount, Money totalServiceAmount,
                                       Money totalDepositAmount, Money totalFinalThanhToanAmount,
                                       Money totalRefundAmount, Money totalDiscountAmount, Money netRevenue,
                                       long completedLichDatCount, long cancelledLichDatCount, Money dichVuRevenue,
                                       Map<PhuongThuc, SignedAmount> thanhtoanBreakdownByMethod) {
}


