package com.badmintonhub.adapter.in.web.booking;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddBookingServiceItemRequest(
        @NotNull UUID serviceItemId,
        @Min(1) int quantity,
        String note
) {
}
