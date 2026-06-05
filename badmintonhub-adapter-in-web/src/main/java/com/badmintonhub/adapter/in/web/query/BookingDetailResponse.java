package com.badmintonhub.adapter.in.web.query;

import com.badmintonhub.application.query.result.BookingServiceItemSummaryResult;
import com.badmintonhub.application.query.result.PaymentSummaryResult;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record BookingDetailResponse(
        UUID id,
        String bookingCode,
        UUID customerId,
        UUID employeeId,
        UUID courtId,
        UUID promotionId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        LocalDateTime actualEndTime,
        BigDecimal depositAmount,
        BigDecimal courtAmount,
        BigDecimal overtimeAmount,
        BigDecimal serviceAmount,
        BigDecimal discountAmount,
        BigDecimal finalAmount,
        String status,
        String cancelledReason,
        List<BookingServiceItemSummaryResult> serviceItems,
        List<PaymentSummaryResult> payments
) {
}
