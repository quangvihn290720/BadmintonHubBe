package com.badmintonhub.application.booking.port.in;

import com.badmintonhub.application.booking.command.CancelBookingCommand;
import com.badmintonhub.application.booking.result.CancelBookingResult;

public interface CancelBookingUseCase {
    CancelBookingResult cancelBooking(CancelBookingCommand command);
}
