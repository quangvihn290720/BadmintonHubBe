package com.badmintonhub.application.lichdat.pricing;

import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.shared.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Phụ thu lố giờ: <=15' miễn phí, <=40' tính 30', còn lại tính 60' theo hệ số khung giờ lúc kết thúc.
 */
public class OvertimeRoundingPricingStrategy implements PricingStrategy {

    private final LoaiSanPricingPort loaisanPricingPort;
    private final KhungGioPricingPort khungGioPricingPort;

    public OvertimeRoundingPricingStrategy(final LoaiSanPricingPort loaisanPricingPort,
                                           final KhungGioPricingPort khungGioPricingPort) {
        this.loaisanPricingPort = Objects.requireNonNull(loaisanPricingPort);
        this.khungGioPricingPort = Objects.requireNonNull(khungGioPricingPort);
    }

    @Override
    public Money calculate(final PricingContext context) {
        final LichDat lichdat = context.lichdat();
        final LocalDateTime actualEndTime = context.actualEndTime();
        final LocalDateTime slotEnd = lichdat.getTimeRange().endTime();
        if (!actualEndTime.isAfter(slotEnd)) {
            return Money.zero();
        }
        final long billedMinutes = roundOvertimeMinutes(Duration.between(slotEnd, actualEndTime).toMinutes());
        if (billedMinutes <= 0) {
            return Money.zero();
        }
        final BigDecimal hours =
                BigDecimal.valueOf(billedMinutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        final BigDecimal multiplier = khungGioPricingPort.multiplierAt(actualEndTime);
        return loaisanPricingPort.basePricePerHour(lichdat.getLoaiSanId()).multiply(hours).multiply(multiplier);
    }

    static long roundOvertimeMinutes(final long rawMinutes) {
        if (rawMinutes <= 15) {
            return 0;
        }
        if (rawMinutes <= 40) {
            return 30;
        }
        return 60;
    }
}
