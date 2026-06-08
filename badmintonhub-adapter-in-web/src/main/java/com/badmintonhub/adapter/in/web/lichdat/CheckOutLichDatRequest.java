package com.badmintonhub.adapter.in.web.lichdat;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CheckOutLichDatRequest(
        @NotNull LocalDateTime actualEndTime,
        String thanhtoanMethod,
        String transactionCode
) {
}

