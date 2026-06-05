package com.badmintonhub.application.booking.command;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.payment.PaymentMethod;

import java.time.LocalDateTime;

public record CheckOutBookingCommand(
        BookingId bookingId,
        EmployeeId employeeId,
        LocalDateTime actualEndTime,
        PaymentMethod paymentMethod,
        String transactionCode
) {
}
