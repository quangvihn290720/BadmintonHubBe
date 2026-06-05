package com.badmintonhub.application.booking.result;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.payment.PaymentId;
import com.badmintonhub.domain.shared.Money;

public record CancelBookingResult(
        BookingId bookingId,
        String bookingCode,
        BookingStatus status,
        String cancelledReason,
        Money refundAmount,
        PaymentId refundPaymentId
) {
}
