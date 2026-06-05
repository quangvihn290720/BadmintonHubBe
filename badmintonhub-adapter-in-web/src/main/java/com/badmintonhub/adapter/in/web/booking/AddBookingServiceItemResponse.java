package com.badmintonhub.adapter.in.web.booking;

import java.math.BigDecimal;
import java.util.UUID;

public record AddBookingServiceItemResponse(
        UUID bookingId,
        UUID serviceItemId,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        BigDecimal updatedBookingServiceAmount
) {
}
