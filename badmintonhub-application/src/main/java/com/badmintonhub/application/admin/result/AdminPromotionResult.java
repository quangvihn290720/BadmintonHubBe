package com.badmintonhub.application.admin.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AdminPromotionResult(UUID id, String code, String discountType, BigDecimal discountValue,
                                   int remainingQuantity, LocalDateTime expiredAt, String status) {
}
