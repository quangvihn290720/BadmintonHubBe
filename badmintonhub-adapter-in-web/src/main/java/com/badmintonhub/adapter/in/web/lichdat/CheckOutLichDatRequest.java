package com.badmintonhub.adapter.in.web.lichdat;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CheckOutLichDatRequest(@NotNull LocalDateTime actualEndTime,
                                     @JsonAlias("paymentMethod") String thanhtoanMethod, String transactionCode,
                                     BigDecimal overtimeAmount) {
}
