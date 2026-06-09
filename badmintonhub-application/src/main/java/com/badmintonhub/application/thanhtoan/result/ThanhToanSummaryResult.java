package com.badmintonhub.application.thanhtoan.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record ThanhToanSummaryResult(
        UUID id,
        UUID lichdatId,
        String type,
        String method,
        BigDecimal amount,
        String status,
        LocalDateTime paidAt
) {
}
