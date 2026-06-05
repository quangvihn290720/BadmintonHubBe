package com.badmintonhub.application.booking.port.in;

import com.badmintonhub.application.booking.command.CheckInBookingCommand;
import com.badmintonhub.application.booking.result.BookingStatusResult;

public interface CheckInBookingUseCase {

    BookingStatusResult checkIn(CheckInBookingCommand command);
}
