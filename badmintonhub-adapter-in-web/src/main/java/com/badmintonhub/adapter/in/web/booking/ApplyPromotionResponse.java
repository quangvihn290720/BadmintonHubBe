package com.badmintonhub.adapter.in.web.booking;

import com.badmintonhub.domain.booking.BookingStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record ApplyPromotionResponse(
        UUID bookingId,
        String promotionCode,
        BigDecimal discountAmount,
        BookingStatus status
) {
}
