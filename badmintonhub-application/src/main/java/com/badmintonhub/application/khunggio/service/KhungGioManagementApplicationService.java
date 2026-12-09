package com.badmintonhub.application.khunggio.service;

import com.badmintonhub.application.khunggio.port.in.KhungGioManagementUseCase;
import com.badmintonhub.application.khunggio.port.out.KhungGioManagementRepository;
import com.badmintonhub.application.khunggio.result.KhungGioResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public class KhungGioManagementApplicationService implements KhungGioManagementUseCase {

    private final KhungGioManagementRepository repository;

    public KhungGioManagementApplicationService(final KhungGioManagementRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<KhungGioResult> listKhungGios() {
        return repository.listKhungGios();
    }

    @Override
    public KhungGioResult createKhungGio(final String name,
                                         final LocalTime startTime,
                                         final LocalTime endTime,
                                         final BigDecimal multiplier,
                                         final LocalDate effectiveFrom,
                                         final LocalDate effectiveTo,
                                         final String status) {
        return repository.createKhungGio(name,
                startTime,
                endTime,
                multiplier,
                effectiveFrom,
                effectiveTo,
                normalizeStatus(status));
    }

    @Override
    public KhungGioResult updateKhungGio(final UUID khungGioId,
                                         final String name,
                                         final LocalTime startTime,
                                         final LocalTime endTime,
                                         final BigDecimal multiplier,
                                         final LocalDate effectiveFrom,
                                         final LocalDate effectiveTo,
                                         final String status) {
        return repository.updateKhungGio(khungGioId,
                name,
                startTime,
                endTime,
                multiplier,
                effectiveFrom,
                effectiveTo,
                normalizeStatus(status));
    }

    @Override
    public KhungGioResult updateKhungGioStatus(final UUID khungGioId, final String status) {
        return repository.updateKhungGioStatus(khungGioId, normalizeStatus(status));
    }

    private String normalizeStatus(final String status) {
        return status == null || status.isBlank() ? "ACTIVE" : status.trim().toUpperCase();
    }
}

