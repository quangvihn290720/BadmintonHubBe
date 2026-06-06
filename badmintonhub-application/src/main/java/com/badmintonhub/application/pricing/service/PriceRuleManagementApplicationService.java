package com.badmintonhub.application.pricing.service;

import com.badmintonhub.application.pricing.port.in.PriceRuleManagementUseCase;
import com.badmintonhub.application.pricing.port.out.PriceRuleManagementRepository;
import com.badmintonhub.application.pricing.result.PriceRuleResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public class PriceRuleManagementApplicationService implements PriceRuleManagementUseCase {

    private final PriceRuleManagementRepository repository;

    public PriceRuleManagementApplicationService(final PriceRuleManagementRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<PriceRuleResult> listPriceRules() {
        return repository.listPriceRules();
    }

    @Override
    public PriceRuleResult createPriceRule(final String name, final LocalTime startTime, final LocalTime endTime,
                                           final BigDecimal multiplier, final LocalDate effectiveFrom,
                                           final LocalDate effectiveTo, final String status) {
        return repository.createPriceRule(name, startTime, endTime, multiplier, effectiveFrom, effectiveTo,
                normalizeStatus(status));
    }

    @Override
    public PriceRuleResult updatePriceRule(final UUID priceRuleId, final String name, final LocalTime startTime,
                                           final LocalTime endTime, final BigDecimal multiplier,
                                           final LocalDate effectiveFrom, final LocalDate effectiveTo,
                                           final String status) {
        return repository.updatePriceRule(priceRuleId, name, startTime, endTime, multiplier, effectiveFrom,
                effectiveTo, normalizeStatus(status));
    }

    @Override
    public PriceRuleResult updatePriceRuleStatus(final UUID priceRuleId, final String status) {
        return repository.updatePriceRuleStatus(priceRuleId, normalizeStatus(status));
    }

    private String normalizeStatus(final String status) {
        return status == null || status.isBlank() ? "ACTIVE" : status.trim().toUpperCase();
    }
}
