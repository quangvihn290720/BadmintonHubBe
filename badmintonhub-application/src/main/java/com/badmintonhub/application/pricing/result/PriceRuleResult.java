package com.badmintonhub.application.pricing.result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record PriceRuleResult(UUID id, String name, LocalTime startTime, LocalTime endTime, BigDecimal multiplier,
                              LocalDate effectiveFrom, LocalDate effectiveTo, String status) {
}
