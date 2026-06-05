package com.badmintonhub.application.booking.command;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.payment.PaymentMethod;
import com.badmintonhub.domain.shared.Money;

public record CancelBookingCommand(
        BookingId bookingId,
        EmployeeId employeeId,
        String reason,
        Money refundAmount,
        PaymentMethod refundPaymentMethod,
        String transactionCode
) {
}
