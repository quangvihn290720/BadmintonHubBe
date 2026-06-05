package com.badmintonhub.application.report.port.in;

import com.badmintonhub.application.report.result.DailyRevenueReportResult;

import java.time.LocalDate;

public interface GetDailyRevenueReportUseCase {
    DailyRevenueReportResult getDailyRevenue(LocalDate date);
}
