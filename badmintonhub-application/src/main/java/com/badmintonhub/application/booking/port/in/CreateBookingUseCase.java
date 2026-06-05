package com.badmintonhub.application.booking.port.in;

import com.badmintonhub.application.booking.command.CreateBookingCommand;
import com.badmintonhub.application.booking.result.CreateBookingResult;

public interface CreateBookingUseCase {
    CreateBookingResult createBooking(CreateBookingCommand command);
}
