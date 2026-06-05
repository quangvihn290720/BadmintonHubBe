package com.badmintonhub.adapter.in.web.booking;

import com.badmintonhub.domain.booking.BookingStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record CancelBookingResponse(
        UUID bookingId,
        String bookingCode,
        BookingStatus status,
        String cancelledReason,
        BigDecimal refundAmount,
        UUID refundPaymentId
) {
}
