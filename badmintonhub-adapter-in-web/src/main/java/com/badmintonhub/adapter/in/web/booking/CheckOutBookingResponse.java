package com.badmintonhub.adapter.in.web.booking;

import com.badmintonhub.domain.booking.BookingStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record CheckOutBookingResponse(
        UUID bookingId,
        String bookingCode,
        BookingStatus status,
        BigDecimal courtAmount,
        BigDecimal overtimeAmount,
        BigDecimal serviceAmount,
        BigDecimal discountAmount,
        BigDecimal depositAmount,
        BigDecimal finalAmount,
        UUID paymentId
) {
}
