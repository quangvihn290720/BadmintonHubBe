package com.badmintonhub.application.khunggio.result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record KhungGioResult(UUID id, String name, LocalTime startTime, LocalTime endTime, BigDecimal multiplier,
                              LocalDate effectiveFrom, LocalDate effectiveTo, String status) {
}

