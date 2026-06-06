package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ScheduleBookingResult(UUID bookingId, String bookingCode, UUID courtId, String courtCode,
                                    LocalDateTime startTime, LocalDateTime endTime, String status,
                                    BigDecimal depositAmount, UUID customerId, String customerName, String customerPhone,
                                    LocalDateTime actualEndTime, BigDecimal courtAmount, BigDecimal overtimeAmount,
                                    BigDecimal serviceAmount, BigDecimal discountAmount, BigDecimal finalAmount,
                                    List<BookingServiceItemSummaryResult> serviceItems) {
}
