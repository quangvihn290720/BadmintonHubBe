package com.badmintonhub.application.booking.result;

import com.badmintonhub.domain.booking.BookingId;
import com.badmintonhub.domain.booking.BookingStatus;
import com.badmintonhub.domain.shared.Money;

public record ApplyPromotionResult(
        BookingId bookingId,
        String promotionCode,
        Money discountAmount,
        BookingStatus status
) {
}
