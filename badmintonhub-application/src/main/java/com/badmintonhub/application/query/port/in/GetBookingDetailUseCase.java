package com.badmintonhub.application.query.port.in;

import com.badmintonhub.application.query.result.BookingDetailResult;

import java.util.UUID;

public interface GetBookingDetailUseCase {
    BookingDetailResult getBookingDetail(UUID bookingId);
}
