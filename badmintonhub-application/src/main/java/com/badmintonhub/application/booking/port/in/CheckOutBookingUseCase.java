package com.badmintonhub.application.booking.port.in;

import com.badmintonhub.application.booking.command.CheckOutBookingCommand;
import com.badmintonhub.application.booking.result.CheckOutBookingResult;

public interface CheckOutBookingUseCase {

    CheckOutBookingResult checkOut(CheckOutBookingCommand command);
}
