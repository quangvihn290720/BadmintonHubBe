package com.badmintonhub.application.booking.command;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.serviceitem.ServiceItemId;

public record AddBookingServiceItemCommand(
        BookingId bookingId,
        EmployeeId employeeId,
        ServiceItemId serviceItemId,
        int quantity,
        String note
) {
}
