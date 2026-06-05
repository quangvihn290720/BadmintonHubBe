package com.badmintonhub.application.booking.command;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.employee.EmployeeId;

public record ApplyPromotionCommand(BookingId bookingId, EmployeeId employeeId, String promotionCode) {
}
