package com.badmintonhub.adapter.in.web.booking;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record CreateBookingRequest(
        UUID customerId,
        @NotNull UUID employeeId,
        @NotNull UUID courtId,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime,
        @DecimalMin(value = "0.00") BigDecimal depositAmount,
        String depositPaymentMethod,
        String depositTransactionCode
) {
}
