package com.badmintonhub.application.pricing.port.out;

import com.badmintonhub.application.pricing.result.PriceRuleResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public interface PriceRuleManagementRepository {
    List<PriceRuleResult> listPriceRules();
    PriceRuleResult createPriceRule(String name, LocalTime startTime, LocalTime endTime, BigDecimal multiplier,
                                    LocalDate effectiveFrom, LocalDate effectiveTo, String status);
    PriceRuleResult updatePriceRule(UUID priceRuleId, String name, LocalTime startTime, LocalTime endTime,
                                    BigDecimal multiplier, LocalDate effectiveFrom, LocalDate effectiveTo,
                                    String status);
    PriceRuleResult updatePriceRuleStatus(UUID priceRuleId, String status);
}
