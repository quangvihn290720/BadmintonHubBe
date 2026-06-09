package com.badmintonhub.adapter.in.web.khunggio;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

record KhungGioRequest(@NotBlank String name, @NotNull LocalTime startTime, @NotNull LocalTime endTime,
                       @NotNull @DecimalMin("0.01") BigDecimal multiplier, @NotNull LocalDate effectiveFrom,
                       LocalDate effectiveTo, @NotBlank String status) {
}
