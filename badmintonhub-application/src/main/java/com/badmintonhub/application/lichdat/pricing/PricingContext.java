package com.badmintonhub.application.lichdat.pricing;

import com.badmintonhub.domain.lichdat.LichDat;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Dữ liệu đầu vào chung cho mọi chiến lược tính giá.
 */
public record PricingContext(LichDat lichdat, LocalDateTime actualEndTime) {

    public PricingContext {
        Objects.requireNonNull(lichdat);
        Objects.requireNonNull(actualEndTime);
    }
}
