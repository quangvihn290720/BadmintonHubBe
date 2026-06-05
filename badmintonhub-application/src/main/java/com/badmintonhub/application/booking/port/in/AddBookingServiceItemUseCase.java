package com.badmintonhub.application.booking.port.in;

import com.badmintonhub.application.booking.command.AddBookingServiceItemCommand;
import com.badmintonhub.application.booking.result.AddBookingServiceItemResult;

public interface AddBookingServiceItemUseCase {

    AddBookingServiceItemResult addServiceItem(AddBookingServiceItemCommand command);
}
