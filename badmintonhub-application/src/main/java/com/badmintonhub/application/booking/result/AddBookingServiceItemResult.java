package com.badmintonhub.application.booking.result;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.serviceitem.ServiceItemId;
import com.badmintonhub.domain.shared.Money;

public record AddBookingServiceItemResult(
        BookingId bookingId,
        ServiceItemId serviceItemId,
        int quantity,
        Money unitPrice,
        Money lineTotal,
        Money updatedBookingServiceAmount
) {
}
