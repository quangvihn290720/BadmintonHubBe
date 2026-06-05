package com.badmintonhub.adapter.in.web.booking;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record CancelBookingRequest(
        @NotBlank String reason,
        @DecimalMin("0.00") BigDecimal refundAmount,
        String refundPaymentMethod,
        String transactionCode
) {
}
