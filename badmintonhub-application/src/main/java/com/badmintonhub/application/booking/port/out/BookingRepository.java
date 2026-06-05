package com.badmintonhub.application.booking.port.out;

import com.badmintonhub.domain.booking.Booking;
import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.shared.TimeRange;

import java.util.Optional;

public interface BookingRepository {

    boolean existsOverlappingBooking(CourtId courtId, TimeRange timeRange);

    Optional<Booking> findById(BookingId bookingId);

    Booking save(Booking booking);
}
