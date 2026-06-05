package com.badmintonhub.application.query.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PromotionSummaryResult(UUID id, String code, String discountType, BigDecimal discountValue,
                                     int remainingQuantity, LocalDateTime expiredAt, String status) {
}
