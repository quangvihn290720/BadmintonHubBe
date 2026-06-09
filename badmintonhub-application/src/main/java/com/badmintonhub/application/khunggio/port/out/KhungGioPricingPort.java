package com.badmintonhub.application.khunggio.port.out;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface KhungGioPricingPort {

    record KhungGioSnapshot(UUID khungGioId, BigDecimal heSoGia) {
    }

    KhungGioSnapshot resolveAt(LocalDateTime instant);

    BigDecimal multiplierAt(LocalDateTime instant);
}
