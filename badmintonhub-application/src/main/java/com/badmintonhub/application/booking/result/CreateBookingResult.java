package com.badmintonhub.application.booking.result;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.booking.BookingStatus;

public record CreateBookingResult(BookingId bookingId, String bookingCode, BookingStatus status) {
}
