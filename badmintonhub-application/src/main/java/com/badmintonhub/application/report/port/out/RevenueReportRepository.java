package com.badmintonhub.application.report.port.out;

import com.badmintonhub.application.report.result.DailyRevenueReportResult;

import java.time.LocalDate;

public interface RevenueReportRepository {
    DailyRevenueReportResult dailyRevenue(LocalDate date);
}
