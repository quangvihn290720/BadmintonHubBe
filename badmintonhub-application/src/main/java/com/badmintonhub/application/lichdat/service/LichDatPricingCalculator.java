package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.loaisan.LoaiSanId;
import com.badmintonhub.domain.shared.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

public class LichDatPricingCalculator {

    private final LoaiSanPricingPort loaisanPricingPort;
    private final KhungGioPricingPort khungGioPricingPort;

    public LichDatPricingCalculator(final LoaiSanPricingPort loaisanPricingPort, final KhungGioPricingPort khungGioPricingPort) {
        this.loaisanPricingPort = Objects.requireNonNull(loaisanPricingPort);
        this.khungGioPricingPort = Objects.requireNonNull(khungGioPricingPort);
    }

    public Money calculateLoaiSanAmount(final LichDat lichdat, final LocalDateTime actualEndTime) {
        final LocalDateTime slotEnd = lichdat.getTimeRange().endTime();
        final LocalDateTime billableEnd = actualEndTime.isAfter(slotEnd) ? slotEnd : actualEndTime;
        final long minutes = Duration.between(lichdat.getTimeRange().startTime(), billableEnd).toMinutes();
        if (minutes <= 0) {
            return Money.zero();
        }
        final BigDecimal hours = BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        final BigDecimal multiplier = lichdat.getHeSoGiaSnapshot() == null
                ? khungGioPricingPort.multiplierAt(lichdat.getTimeRange().startTime())
                : lichdat.getHeSoGiaSnapshot();
        return loaisanPricingPort.basePricePerHour(lichdat.getLoaiSanId()).multiply(hours).multiply(multiplier);
    }

    public Money calculateOvertimeAmount(final LichDat lichdat, final LocalDateTime actualEndTime) {
        final LocalDateTime slotEnd = lichdat.getTimeRange().endTime();
        if (!actualEndTime.isAfter(slotEnd)) {
            return Money.zero();
        }
        final long rawMinutes = Duration.between(slotEnd, actualEndTime).toMinutes();
        final long billedMinutes = roundOvertimeMinutes(rawMinutes);
        if (billedMinutes <= 0) {
            return Money.zero();
        }
        final BigDecimal hours = BigDecimal.valueOf(billedMinutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        final BigDecimal multiplier = khungGioPricingPort.multiplierAt(actualEndTime);
        return loaisanPricingPort.basePricePerHour(lichdat.getLoaiSanId()).multiply(hours).multiply(multiplier);
    }

    public KhungGioPricingPort.KhungGioSnapshot resolveKhungGioForCreate(final LocalDateTime startTime) {
        return khungGioPricingPort.resolveAt(startTime);
    }

    private long roundOvertimeMinutes(final long rawMinutes) {
        if (rawMinutes <= 15) {
            return 0;
        }
        if (rawMinutes <= 40) {
            return 30;
        }
        return 60;
    }
}
