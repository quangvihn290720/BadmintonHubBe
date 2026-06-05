package com.badmintonhub.application.report.service;

import com.badmintonhub.application.report.port.in.GetDailyRevenueReportUseCase;
import com.badmintonhub.application.report.port.out.RevenueReportRepository;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;

import java.time.LocalDate;
import java.util.Objects;

public class DailyRevenueReportApplicationService implements GetDailyRevenueReportUseCase {

    private final RevenueReportRepository repository;

    public DailyRevenueReportApplicationService(final RevenueReportRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public DailyRevenueReportResult getDailyRevenue(final LocalDate date) {
        return repository.dailyRevenue(Objects.requireNonNull(date));
    }
}
