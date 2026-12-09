package com.badmintonhub.application.khunggio.port.out;

import com.badmintonhub.application.khunggio.result.KhungGioResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

public interface KhungGioManagementRepository {
    List<KhungGioResult> listKhungGios();

    KhungGioResult createKhungGio(String name,
                                  LocalTime startTime,
                                  LocalTime endTime,
                                  BigDecimal multiplier,
                                  LocalDate effectiveFrom,
                                  LocalDate effectiveTo,
                                  String status);

    KhungGioResult updateKhungGio(UUID khungGioId,
                                  String name,
                                  LocalTime startTime,
                                  LocalTime endTime,
                                  BigDecimal multiplier,
                                  LocalDate effectiveFrom,
                                  LocalDate effectiveTo,
                                  String status);

    KhungGioResult updateKhungGioStatus(UUID khungGioId, String status);
}

