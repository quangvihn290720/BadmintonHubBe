package com.badmintonhub.application.booking.command;

import com.badmintonhub.domain.court.CourtId;
import com.badmintonhub.domain.customer.CustomerId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;
import com.badmintonhub.domain.shared.TimeRange;
import com.badmintonhub.domain.payment.PaymentMethod;

public record CreateBookingCommand(CustomerId customerId, EmployeeId employeeId, CourtId courtId, TimeRange timeRange,
                                   Money depositAmount, PaymentMethod depositPaymentMethod,
                                   String depositTransactionCode) {

    public CreateBookingCommand(final CustomerId customerId, final EmployeeId employeeId,
                                final CourtId courtId, final TimeRange timeRange,
                                final Money depositAmount) {
        this(customerId, employeeId, courtId, timeRange, depositAmount, PaymentMethod.CASH, null);
    }

    public CreateBookingCommand {
        if (employeeId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Employee id must not be null");
        }

        if (courtId == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Court id must not be null");
        }

        if (timeRange == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Booking time range must not be null");
        }

        if (depositAmount == null) {
            depositAmount = Money.zero();
        }

        if (depositPaymentMethod == null) {
            depositPaymentMethod = PaymentMethod.CASH;
        }
    }
}
