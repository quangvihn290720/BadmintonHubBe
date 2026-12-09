package com.badmintonhub.application.lichdat.service;

import com.badmintonhub.application.khunggio.port.out.KhungGioPricingPort;
import com.badmintonhub.application.lichdat.pricing.KhungGioSlotPricingStrategy;
import com.badmintonhub.application.lichdat.pricing.OvertimeRoundingPricingStrategy;
import com.badmintonhub.application.lichdat.pricing.PricingContext;
import com.badmintonhub.application.lichdat.pricing.PricingStrategy;
import com.badmintonhub.application.loaisan.port.out.LoaiSanPricingPort;
import com.badmintonhub.domain.lichdat.LichDat;
import com.badmintonhub.domain.shared.Money;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Context của Strategy pattern: ủy quyền việc tính từng thành phần giá cho các {@link PricingStrategy}.
 */
public class LichDatPricingCalculator {

    private final KhungGioPricingPort khungGioPricingPort;
    private final PricingStrategy slotPricingStrategy;
    private final PricingStrategy overtimePricingStrategy;

    public LichDatPricingCalculator(final LoaiSanPricingPort loaisanPricingPort,
                                    final KhungGioPricingPort khungGioPricingPort) {
        this(khungGioPricingPort,
                new KhungGioSlotPricingStrategy(loaisanPricingPort, khungGioPricingPort),
                new OvertimeRoundingPricingStrategy(loaisanPricingPort, khungGioPricingPort));
    }

    public LichDatPricingCalculator(final KhungGioPricingPort khungGioPricingPort,
                                    final PricingStrategy slotPricingStrategy,
                                    final PricingStrategy overtimePricingStrategy) {
        this.khungGioPricingPort = Objects.requireNonNull(khungGioPricingPort);
        this.slotPricingStrategy = Objects.requireNonNull(slotPricingStrategy);
        this.overtimePricingStrategy = Objects.requireNonNull(overtimePricingStrategy);
    }

    public Money calculateLoaiSanAmount(final LichDat lichdat, final LocalDateTime actualEndTime) {
        return slotPricingStrategy.calculate(new PricingContext(lichdat, actualEndTime));
    }

    public Money calculateOvertimeAmount(final LichDat lichdat, final LocalDateTime actualEndTime) {
        return overtimePricingStrategy.calculate(new PricingContext(lichdat, actualEndTime));
    }

    public KhungGioPricingPort.KhungGioSnapshot resolveKhungGioForCreate(final LocalDateTime startTime) {
        return khungGioPricingPort.resolveAt(startTime);
    }
}
