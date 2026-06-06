package com.badmintonhub.adapter.in.web.report;

import com.badmintonhub.adapter.in.web.shared.ApiResponse;
import com.badmintonhub.application.report.port.in.GetDailyRevenueReportUseCase;
import com.badmintonhub.application.report.result.DailyRevenueReportResult;
import com.badmintonhub.application.report.result.SignedAmount;
import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.shared.Money;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final GetDailyRevenueReportUseCase getDailyRevenueReportUseCase;

    public ReportController(final GetDailyRevenueReportUseCase getDailyRevenueReportUseCase) {
        this.getDailyRevenueReportUseCase = getDailyRevenueReportUseCase;
    }

    @GetMapping("/daily-revenue")
    public ApiResponse<DailyRevenueReportResponse> dailyRevenue(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate date) {
        return ApiResponse.success(toResponse(getDailyRevenueReportUseCase.getDailyRevenue(date)));
    }

    @GetMapping("/revenue-range")
    public ApiResponse<List<DailyRevenueReportResponse>> revenueRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) final LocalDate to) {
        final LocalDate end = to.isBefore(from) ? from : to;
        final List<DailyRevenueReportResponse> response = new ArrayList<>();
        LocalDate cursor = from;
        while (!cursor.isAfter(end)) {
            response.add(toResponse(getDailyRevenueReportUseCase.getDailyRevenue(cursor)));
            cursor = cursor.plusDays(1);
        }
        return ApiResponse.success(response);
    }

    private DailyRevenueReportResponse toResponse(final DailyRevenueReportResult result) {
        return new DailyRevenueReportResponse(
                result.date(),
                amount(result.totalCourtAmount()),
                amount(result.totalServiceAmount()),
                amount(result.totalDepositAmount()),
                amount(result.totalFinalPaymentAmount()),
                amount(result.totalRefundAmount()),
                amount(result.totalDiscountAmount()),
                amount(result.netRevenue()),
                result.completedBookingCount(),
                result.cancelledBookingCount(),
                amount(result.serviceItemRevenue()),
                breakdown(result.paymentBreakdownByMethod())
        );
    }

    private BigDecimal amount(final Money money) {
        return money.amount();
    }

    private Map<String, BigDecimal> breakdown(final Map<PaymentMethod, SignedAmount> source) {
        final Map<String, BigDecimal> response = new LinkedHashMap<>();
        source.forEach((method, amount) -> response.put(method.name(), amount.amount()));
        return response;
    }
}
