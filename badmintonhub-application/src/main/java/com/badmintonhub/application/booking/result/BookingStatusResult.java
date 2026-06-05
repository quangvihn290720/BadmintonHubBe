package com.badmintonhub.application.booking.result;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.booking.BookingStatus;

public record BookingStatusResult(
        BookingId bookingId,
        String bookingCode,
        BookingStatus status
) {
}
