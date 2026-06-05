package com.badmintonhub.application.booking.result;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.payment.PaymentId;
import com.badmintonhub.domain.shared.Money;

public record CheckOutBookingResult(
        BookingId bookingId,
        String bookingCode,
        BookingStatus status,
        Money courtAmount,
        Money overtimeAmount,
        Money serviceAmount,
        Money discountAmount,
        Money depositAmount,
        Money finalAmount,
        PaymentId paymentId
) {
}
