package com.badmintonhub.adapter.in.web.booking;

import com.badmintonhub.domain.booking.BookingStatus;

import java.util.UUID;

public record CreateBookingResponse(UUID bookingId, String bookingCode, BookingStatus status) {
}
