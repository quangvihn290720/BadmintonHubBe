package com.badmintonhub.adapter.in.web.booking;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CheckOutBookingRequest(
        @NotNull LocalDateTime actualEndTime,
        String paymentMethod,
        String transactionCode
) {
}
