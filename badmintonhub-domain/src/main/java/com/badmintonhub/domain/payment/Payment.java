package com.badmintonhub.domain.payment;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.employee.EmployeeId;
import com.badmintonhub.domain.shared.BusinessException;
import com.badmintonhub.domain.shared.ErrorCode;
import com.badmintonhub.domain.shared.Money;

import java.time.LocalDateTime;
import java.util.Objects;

public class Payment {

    private final PaymentId id;
    private final BookingId bookingId;
    private final EmployeeId employeeId;
    private final PaymentType type;
    private final PaymentMethod method;
    private final Money amount;
    private final String transactionCode;
    private final PaymentStatus status;
    private final LocalDateTime paidAt;

    private Payment(
            final PaymentId id,
            final BookingId bookingId,
            final EmployeeId employeeId,
            final PaymentType type,
            final PaymentMethod method,
            final Money amount,
            final String transactionCode,
            final PaymentStatus status,
            final LocalDateTime paidAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.bookingId = Objects.requireNonNull(bookingId);
        this.employeeId = Objects.requireNonNull(employeeId);
        this.type = Objects.requireNonNull(type);
        this.method = Objects.requireNonNull(method);
        this.amount = validatePositive(amount);
        this.transactionCode = transactionCode;
        this.status = Objects.requireNonNull(status);
        this.paidAt = Objects.requireNonNull(paidAt);
    }

    public static Payment success(
            final BookingId bookingId,
            final EmployeeId employeeId,
            final PaymentType type,
            final PaymentMethod method,
            final Money amount,
            final String transactionCode
    ) {
        return new Payment(PaymentId.newId(), bookingId, employeeId, type, method, amount, transactionCode, PaymentStatus.SUCCESS, LocalDateTime.now());
    }

    private Money validatePositive(final Money amount) {
        if (amount == null || amount.amount().signum() <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Payment amount must be positive");
        }
        return amount;
    }

    public PaymentId getId() {
        return id;
    }

    public BookingId getBookingId() {
        return bookingId;
    }

    public EmployeeId getEmployeeId() {
        return employeeId;
    }

    public PaymentType getType() {
        return type;
    }

    public PaymentMethod getMethod() {
        return method;
    }

    public Money getAmount() {
        return amount;
    }

    public String getTransactionCode() {
        return transactionCode;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}
